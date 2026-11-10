package org.ru.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ru.client.HotelClient;
import org.ru.handler.exception.BookingManagerServiceException;
import org.ru.handler.exception.BookingNotFoundException;
import org.ru.handler.exception.HotelCallException;
import org.ru.handler.exception.HotelServiceUnavailableException;
import org.ru.handler.exception.RoomNotFoundException;
import org.ru.handler.exception.RoomUnavailableException;
import org.ru.handler.exception.UserHasNoPermissionException;
import org.ru.mapper.BookingEntityMapper;
import org.ru.model.dto.AvailableRoomDto;
import org.ru.model.dto.BookingInfoDto;
import org.ru.model.dto.ConfirmAvailabilityRequest;
import org.ru.model.dto.CreateBookingRequestDto;
import org.ru.model.dto.PageDto;
import org.ru.model.dto.ReleaseRoomRequest;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.entity.BookingEntity;
import org.ru.model.enums.BookingStatus;
import org.ru.repository.BookingRepository;
import org.ru.util.SecurityUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SecurityUtils securityUtils;
    private final BookingEntityMapper bookingMapper;
    private final BookingStateService stateService;
    private final HotelClient hotelClient;

    public BookingInfoDto createBooking(@NonNull CreateBookingRequestDto dto) {
        Long userId = securityUtils.getCurrentUserId();
        String requestId = dto.requestId() == null || dto.requestId().isBlank()
                ? UUID.randomUUID().toString()
                : dto.requestId();

        Optional<BookingEntity> existing = stateService.findByRequestId(requestId);
        if (existing.isPresent()) {
            BookingEntity booking = existing.get();
            if (!samePayload(booking, dto, dto.roomId())) {
                throw new BookingManagerServiceException(
                        "Запрос %s уже обработан с другими параметрами".formatted(requestId),
                        null, HttpStatus.CONFLICT);
            }
            log.info("requestId={} duplicate create, bookingId={} status={}",
                    requestId, booking.getId(), booking.getStatus());
            return bookingMapper.bookingEntityToDto(booking);
        }

        Long roomId = resolveRoomId(dto, requestId);

        BookingStateService.CreateBookingResult created;
        try {
            created = stateService.createPending(userId, dto, roomId, requestId);
        } catch (DataIntegrityViolationException e) {
            return stateService.findByRequestId(requestId)
                    .map(bookingMapper::bookingEntityToDto)
                    .orElseThrow(() -> e);
        }
        if (!created.created()) {
            BookingEntity concurrent = created.booking();
            if (!samePayload(concurrent, dto, roomId)) {
                throw new BookingManagerServiceException(
                        "Запрос %s уже обработан с другими параметрами".formatted(requestId),
                        null, HttpStatus.CONFLICT);
            }
            log.info("requestId={} duplicate create, bookingId={} status={}",
                    requestId, concurrent.getId(), concurrent.getStatus());
            return bookingMapper.bookingEntityToDto(concurrent);
        }

        Long bookingId = created.booking().getId();
        log.info("bookingId={} requestId={} created PENDING roomId={}",
                bookingId, requestId, roomId);

        try {
            RoomAvailabilityDto availability = hotelClient.confirm(roomId,
                    new ConfirmAvailabilityRequest(bookingId, requestId,
                            dto.startDate(), dto.endDate()));
            log.info("bookingId={} confirm OK occupancyId={} status={}",
                    bookingId, availability.occupancyId(), availability.status());
        } catch (HotelCallException e) {
            log.warn("bookingId={} confirm failed: {}", bookingId, e.getMessage());
            compensate(bookingId, roomId, requestId, e.mayHaveCreatedHold());
            throw mapHotelFailure(e, roomId);
        }

        if (!stateService.markConfirmed(bookingId)) {
            log.warn("bookingId={} cannot transition PENDING -> CONFIRMED", bookingId);
            compensate(bookingId, roomId, requestId, true);
            throw new BookingManagerServiceException(
                    "Не удалось подтвердить бронирование", null, HttpStatus.CONFLICT);
        }
        log.info("bookingId={} PENDING -> CONFIRMED", bookingId);
        return stateService.get(bookingId);
    }

    @Transactional(readOnly = true)
    public PageDto<BookingInfoDto> getBookings(int page, int size, BookingStatus status) {
        Long currentUserId = securityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<BookingEntity> result = status == null
                ? bookingRepository.findAllByUserId(currentUserId, pageable)
                : bookingRepository.findAllByUserIdAndStatus(currentUserId, status, pageable);
        return PageDto.from(result, bookingMapper::bookingEntityToDto);
    }

    @Transactional(readOnly = true)
    public BookingInfoDto getBookingById(@NonNull Long id) {
        Long currentUserId = securityUtils.getCurrentUserId();
        BookingEntity bookingEntity = bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
        if (!bookingEntity.getUserId().equals(currentUserId)) {
            throw new UserHasNoPermissionException();
        }
        return bookingMapper.bookingEntityToDto(bookingEntity);
    }

    public void deleteBookingById(@NonNull Long id) {
        Long currentUserId = securityUtils.getCurrentUserId();
        BookingEntity booking = bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
        if (!booking.getUserId().equals(currentUserId)) {
            throw new UserHasNoPermissionException();
        }

        BookingStatus status = booking.getStatus();
        if (status == BookingStatus.CONFIRMED) {
            stateService.cancelConfirmed(id);
            log.info("bookingId={} CONFIRMED -> CANCELLED", id);
        } else if (status == BookingStatus.PENDING) {
            stateService.markCancelled(id);
            log.info("bookingId={} PENDING -> CANCELLED", id);
        }

        try {
            hotelClient.release(booking.getRoomId(),
                    new ReleaseRoomRequest(id, booking.getRequestId()));
            log.info("bookingId={} release on delete OK", id);
        } catch (Exception e) {
            log.error("bookingId={} release on delete FAILED", id, e);
        }
    }

    private boolean samePayload(BookingEntity existing, CreateBookingRequestDto dto, Long roomId) {
        boolean sameRoom = Boolean.TRUE.equals(dto.autoSelect())
                || Objects.equals(existing.getRoomId(), roomId);
        return sameRoom
                && existing.getStartDate().isEqual(dto.startDate())
                && existing.getEndDate().isEqual(dto.endDate());
    }

    private Long resolveRoomId(CreateBookingRequestDto dto, String requestId) {
        if (!Boolean.TRUE.equals(dto.autoSelect())) {
            return dto.roomId();
        }
        List<AvailableRoomDto> rooms;
        try {
            rooms = hotelClient.findAvailableRooms(dto.startDate(), dto.endDate());
        } catch (HotelCallException e) {
            log.warn("requestId={} auto-select failed: {}", requestId, e.getMessage());
            throw mapHotelFailure(e, null);
        }
        if (rooms.isEmpty()) {
            log.info("requestId={} auto-select: no free rooms for {}..{}",
                    requestId, dto.startDate(), dto.endDate());
            throw new RoomUnavailableException("Нет свободных номеров на выбранные даты");
        }
        Long picked = rooms.getFirst().id();
        log.info("requestId={} auto-selected roomId={} ({} candidates)",
                requestId, picked, rooms.size());
        return picked;
    }

    private void compensate(Long bookingId, Long roomId, String requestId, boolean mayHaveHold) {
        boolean cancelled = stateService.markCancelled(bookingId);
        if (cancelled) {
            log.info("bookingId={} PENDING -> CANCELLED", bookingId);
        } else {
            BookingStatus status = stateService.getStatus(bookingId);
            log.info("bookingId={} already terminal: {}", bookingId, status);
            if (status == BookingStatus.CONFIRMED) {
                return;
            }
        }

        if (!mayHaveHold) {
            return;
        }
        try {
            hotelClient.release(roomId, new ReleaseRoomRequest(bookingId, requestId));
            log.info("bookingId={} compensation release OK", bookingId);
        } catch (Exception e) {
            log.error("bookingId={} compensation release FAILED", bookingId, e);
        }
    }

    private BookingManagerServiceException mapHotelFailure(HotelCallException e, Long roomId) {
        if (e.getStatus() != null) {
            int code = e.getStatus().value();
            if (code == 409) {
                return new RoomUnavailableException("Номер недоступен на выбранные даты");
            }
            if (code == 404 && roomId != null) {
                return new RoomNotFoundException(roomId);
            }
            if (code == 400) {
                return new BookingManagerServiceException(
                        "Некорректные даты бронирования", null, HttpStatus.BAD_REQUEST);
            }
        }
        return new HotelServiceUnavailableException(
                "Сервис отелей недоступен, бронирование отменено");
    }
}
