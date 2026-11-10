package org.ru.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ru.handler.exception.HotelManagerServiceException;
import org.ru.handler.exception.HotelNotFoundException;
import org.ru.handler.exception.IdempotencyConflictException;
import org.ru.handler.exception.OccupancyReleasedException;
import org.ru.handler.exception.RoomDatesConflictException;
import org.ru.handler.exception.RoomNotAvailableException;
import org.ru.handler.exception.RoomNotFoundException;
import org.ru.mapper.RoomAvailabilityEntityMapper;
import org.ru.mapper.RoomEntityMapper;
import org.ru.model.dto.ConfirmAvailabilityRequestDto;
import org.ru.model.dto.ReleaseRoomRequestDto;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.dto.RoomCreateRequestDto;
import org.ru.model.dto.RoomDto;
import org.ru.model.dto.RoomStatisticsDto;
import org.ru.model.dto.RoomUpdateRequestDto;
import org.ru.model.dto.RoomUtilizationDto;
import org.ru.model.entity.RoomEntity;
import org.ru.model.entity.RoomOccupancyEntity;
import org.ru.model.enums.OccupancyStatus;
import org.ru.repository.RoomOccupancyRepository;
import org.ru.repository.RoomRepository;
import org.ru.service.HotelService;
import org.ru.service.RoomService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private static final Map<String, String> ROOM_SORT_FIELDS = Map.of(
            "id", "id",
            "number", "number",
            "hotelId", "hotelId",
            "available", "available",
            "timesBooked", "timesBooked");

    private static final double HOURS_PER_DAY = 24.0;

    private final RoomRepository roomRepository;
    private final RoomOccupancyRepository occupancyRepository;
    private final HotelService hotelService;
    private final RoomEntityMapper roomEntityMapper;
    private final RoomAvailabilityEntityMapper roomAvailabilityEntityMapper;

    @Transactional
    @Override
    public RoomDto saveRoom(RoomCreateRequestDto roomCreateRequestDto) {
        if (!hotelService.existsById(roomCreateRequestDto.hotelId())) {
            throw new HotelNotFoundException(roomCreateRequestDto.hotelId());
        }
        RoomEntity roomEntity = new RoomEntity();
        roomEntity.setNumber(roomCreateRequestDto.number());
        roomEntity.setHotelId(roomCreateRequestDto.hotelId());
        roomEntity.setAvailable(true);
        roomEntity.setTimesBooked(0);
        return roomEntityMapper.roomEntityToDto(roomRepository.save(roomEntity));
    }

    @Transactional(readOnly = true)
    @Override
    public RoomDto getRoom(Long id) {
        return roomEntityMapper.roomEntityToDto(findRoom(id));
    }

    @Transactional
    @Override
    public RoomDto updateRoom(Long id, RoomUpdateRequestDto request) {
        RoomEntity room = findRoom(id);
        if (request.number() != null) {
            room.setNumber(request.number());
        }
        if (request.available() != null) {
            room.setAvailable(request.available());
        }
        return roomEntityMapper.roomEntityToDto(room);
    }

    @Transactional
    @Override
    public void deleteRoom(Long id) {
        roomRepository.delete(findRoom(id));
    }

    @Transactional(readOnly = true)
    @Override
    public List<RoomDto> getRooms(Long hotelId, Boolean available, String sortBy, String sortDir) {
        if (hotelId != null && !hotelService.existsById(hotelId)) {
            throw new HotelNotFoundException(hotelId);
        }
        return roomRepository.findByFilters(hotelId, available, resolveSort(sortBy, sortDir)).stream()
                .map(roomEntityMapper::roomEntityToDto)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<RoomDto> getRecommendedRooms() {
        return getRooms(null, true, "timesBooked", "asc");
    }

    @Transactional(readOnly = true)
    @Override
    public List<RoomDto> getAvailableRooms(OffsetDateTime startDate, OffsetDateTime endDate) {
        validateDates(startDate, endDate);
        return roomRepository.findAvailableForPeriod(startDate, endDate, OccupancyStatus.ACTIVE)
                .stream()
                .map(roomEntityMapper::roomEntityToDto)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public RoomStatisticsDto getStatistics(Long hotelId, OffsetDateTime from, OffsetDateTime to) {
        validateDates(from, to);
        if (hotelId != null && !hotelService.existsById(hotelId)) {
            throw new HotelNotFoundException(hotelId);
        }

        List<RoomEntity> rooms = hotelId == null
                ? roomRepository.findAll()
                : roomRepository.findAllByHotelId(hotelId);
        Set<Long> roomIds = rooms.stream().map(RoomEntity::getId).collect(Collectors.toSet());

        List<RoomOccupancyEntity> occupancies = occupancyRepository
                .findActiveInPeriod(OccupancyStatus.ACTIVE, from, to)
                .stream()
                .filter(occupancy -> roomIds.contains(occupancy.getRoomId()))
                .toList();
        Map<Long, List<RoomOccupancyEntity>> byRoom = occupancies.stream()
                .collect(Collectors.groupingBy(RoomOccupancyEntity::getRoomId));

        double periodDays = daysBetween(from, to);
        List<RoomUtilizationDto> perRoom = rooms.stream()
                .map(room -> toUtilization(room, byRoom.getOrDefault(room.getId(), List.of()), periodDays))
                .sorted(Comparator.comparing(RoomUtilizationDto::number))
                .toList();

        double occupiedRoomDays = rooms.stream()
                .mapToDouble(room -> byRoom.getOrDefault(room.getId(), List.of()).stream()
                        .mapToDouble(this::overlapDays)
                        .sum())
                .sum();
        double capacityRoomDays = periodDays * rooms.size();
        double utilization = capacityRoomDays == 0
                ? 0
                : occupiedRoomDays / capacityRoomDays * 100;

        return new RoomStatisticsDto(hotelId, from, to, rooms.size(), occupancies.size(),
                round2(occupiedRoomDays), round2(utilization), perRoom);
    }

    @Transactional
    @Override
    public RoomAvailabilityDto confirmRoomAvailability(Long roomId,
                                                       ConfirmAvailabilityRequestDto request) {
        validateDates(request.startDate(), request.endDate());

        RoomEntity room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        Optional<RoomOccupancyEntity> existing = occupancyRepository.findByRequestId(request.requestId())
                .or(() -> occupancyRepository.findByBookingId(request.bookingId()));
        if (existing.isPresent()) {
            return handleExisting(existing.get(), roomId, request);
        }

        if (!Boolean.TRUE.equals(room.getAvailable())) {
            throw new RoomNotAvailableException(roomId);
        }

        long overlaps = occupancyRepository.countOverlaps(
                roomId, OccupancyStatus.ACTIVE, request.startDate(), request.endDate());
        if (overlaps > 0) {
            throw new RoomDatesConflictException(roomId, request.startDate(), request.endDate());
        }

        RoomOccupancyEntity occupancy = new RoomOccupancyEntity();
        occupancy.setRoomId(roomId);
        occupancy.setBookingId(request.bookingId());
        occupancy.setRequestId(request.requestId());
        occupancy.setStartDate(request.startDate());
        occupancy.setEndDate(request.endDate());
        occupancy.setStatus(OccupancyStatus.ACTIVE);
        occupancyRepository.saveAndFlush(occupancy);

        int booked = room.getTimesBooked() == null ? 0 : room.getTimesBooked();
        room.setTimesBooked(booked + 1);

        log.info("bookingId={} requestId={} occupancyId={} ACTIVE roomId={} {}..{}",
                request.bookingId(), request.requestId(), occupancy.getId(),
                roomId, request.startDate(), request.endDate());
        return roomAvailabilityEntityMapper.roomAvailabilityEntityToDto(occupancy);
    }

    @Transactional
    @Override
    public RoomAvailabilityDto releaseRoom(Long roomId, ReleaseRoomRequestDto request) {
        RoomEntity room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        Optional<RoomOccupancyEntity> existing = occupancyRepository.findByBookingId(request.bookingId());
        if (existing.isEmpty()) {
            log.info("bookingId={} requestId={} release: nothing to release",
                    request.bookingId(), request.requestId());
            return null;
        }

        RoomOccupancyEntity occupancy = existing.get();
        if (!occupancy.getRoomId().equals(roomId)) {
            throw new RoomNotFoundException(roomId);
        }

        if (occupancy.getStatus() == OccupancyStatus.ACTIVE) {
            occupancy.setStatus(OccupancyStatus.RELEASED);
            int booked = room.getTimesBooked() == null ? 0 : room.getTimesBooked();
            room.setTimesBooked(Math.max(0, booked - 1));
            log.info("bookingId={} requestId={} occupancyId={} ACTIVE -> RELEASED",
                    request.bookingId(), request.requestId(), occupancy.getId());
        } else {
            log.info("bookingId={} requestId={} occupancyId={} already RELEASED",
                    request.bookingId(), request.requestId(), occupancy.getId());
        }
        return roomAvailabilityEntityMapper.roomAvailabilityEntityToDto(occupancy);
    }

    private RoomUtilizationDto toUtilization(RoomEntity room,
                                             List<RoomOccupancyEntity> occupancies,
                                             double periodDays) {
        double occupiedDays = occupancies.stream()
                .mapToDouble(this::overlapDays)
                .sum();
        double utilization = periodDays == 0 ? 0 : occupiedDays / periodDays * 100;
        return new RoomUtilizationDto(room.getId(), room.getNumber(), occupancies.size(),
                round2(occupiedDays), round2(utilization));
    }

    private double overlapDays(RoomOccupancyEntity occupancy) {
        OffsetDateTime start = occupancy.getStartDate();
        OffsetDateTime end = occupancy.getEndDate();
        long minutes = Duration.between(start, end).toMinutes();
        return Math.max(0, minutes) / 60.0 / HOURS_PER_DAY;
    }

    private double daysBetween(OffsetDateTime from, OffsetDateTime to) {
        return Duration.between(from, to).toMinutes() / 60.0 / HOURS_PER_DAY;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private Sort resolveSort(String sortBy, String sortDir) {
        String property = ROOM_SORT_FIELDS.get(sortBy);
        if (property == null) {
            throw new HotelManagerServiceException(
                    "Недопустимое поле сортировки: %s".formatted(sortBy), null, HttpStatus.BAD_REQUEST);
        }
        Sort.Direction direction;
        try {
            direction = Sort.Direction.fromString(sortDir);
        } catch (IllegalArgumentException e) {
            throw new HotelManagerServiceException(
                    "Недопустимое направление сортировки: %s".formatted(sortDir),
                    null, HttpStatus.BAD_REQUEST);
        }
        return Sort.by(direction, property);
    }

    private RoomEntity findRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new RoomNotFoundException(id));
    }

    private RoomAvailabilityDto handleExisting(RoomOccupancyEntity existing,
                                               Long roomId,
                                               ConfirmAvailabilityRequestDto request) {
        boolean same = existing.getBookingId().equals(request.bookingId())
                && existing.getRoomId().equals(roomId)
                && existing.getStartDate().isEqual(request.startDate())
                && existing.getEndDate().isEqual(request.endDate());
        if (!same) {
            throw new IdempotencyConflictException(request.requestId());
        }
        if (existing.getStatus() == OccupancyStatus.RELEASED) {
            throw new OccupancyReleasedException(request.bookingId());
        }
        log.info("bookingId={} requestId={} idempotent confirm, occupancyId={}",
                request.bookingId(), request.requestId(), existing.getId());
        return roomAvailabilityEntityMapper.roomAvailabilityEntityToDto(existing);
    }

    private void validateDates(OffsetDateTime start, OffsetDateTime end) {
        if (!start.isBefore(end)) {
            throw new HotelManagerServiceException(
                    "Дата заселения должна быть раньше даты выселения",
                    null, HttpStatus.BAD_REQUEST);
        }
    }
}
