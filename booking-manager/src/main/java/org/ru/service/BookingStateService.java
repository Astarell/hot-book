package org.ru.service;

import lombok.RequiredArgsConstructor;
import org.ru.handler.exception.BookingNotFoundException;
import org.ru.mapper.BookingEntityMapper;
import org.ru.model.dto.BookingInfoDto;
import org.ru.model.dto.CreateBookingRequestDto;
import org.ru.model.entity.BookingEntity;
import org.ru.model.enums.BookingStatus;
import org.ru.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.ru.model.enums.BookingStatus.CONFIRMED;
import static org.ru.model.enums.BookingStatus.PENDING;

@Service
@RequiredArgsConstructor
public class BookingStateService {

    private final BookingRepository bookingRepository;
    private final BookingEntityMapper bookingMapper;

    @Transactional
    public CreateBookingResult createPending(Long userId,
                                             CreateBookingRequestDto dto,
                                             Long roomId,
                                             String requestId) {
        Optional<BookingEntity> existing = bookingRepository.findByRequestId(requestId);
        if (existing.isPresent()) {
            return new CreateBookingResult(existing.get(), false);
        }
        BookingEntity booking = new BookingEntity();
        booking.setUserId(userId);
        booking.setRoomId(roomId);
        booking.setStartDate(dto.startDate());
        booking.setEndDate(dto.endDate());
        booking.setStatus(PENDING);
        booking.setRequestId(requestId);
        bookingRepository.saveAndFlush(booking);
        return new CreateBookingResult(booking, true);
    }

    @Transactional
    public boolean markConfirmed(Long bookingId) {
        return bookingRepository.updateStatus(bookingId, PENDING, CONFIRMED) == 1;
    }

    @Transactional
    public boolean markCancelled(Long bookingId) {
        return bookingRepository.updateStatus(bookingId, PENDING, BookingStatus.CANCELLED) == 1;
    }

    @Transactional
    public boolean cancelConfirmed(Long bookingId) {
        return bookingRepository.updateStatus(bookingId, CONFIRMED, BookingStatus.CANCELLED) == 1;
    }

    @Transactional(readOnly = true)
    public BookingStatus getStatus(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .map(BookingEntity::getStatus)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public BookingInfoDto get(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .map(bookingMapper::bookingEntityToDto)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
    }

    @Transactional(readOnly = true)
    public Optional<BookingEntity> findByRequestId(String requestId) {
        return bookingRepository.findByRequestId(requestId);
    }

    public record CreateBookingResult(BookingEntity booking, boolean created) {
    }
}
