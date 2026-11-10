package org.ru.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ru.handler.exception.RoomDatesConflictException;
import org.ru.model.dto.ConfirmAvailabilityRequestDto;
import org.ru.model.dto.ReleaseRoomRequestDto;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.dto.RoomStatisticsDto;
import org.ru.model.entity.HotelEntity;
import org.ru.model.entity.RoomEntity;
import org.ru.model.enums.OccupancyStatus;
import org.ru.repository.HotelRepository;
import org.ru.repository.RoomOccupancyRepository;
import org.ru.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.OffsetDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "eureka.client.enabled=false")
class RoomServiceImplTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2030-01-10T14:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2030-01-12T12:00:00+03:00");

    @Autowired
    private RoomService roomService;
    @Autowired
    private HotelRepository hotelRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private RoomOccupancyRepository occupancyRepository;

    private Long roomId;

    @BeforeEach
    void setUp() {
        occupancyRepository.deleteAll();
        roomRepository.deleteAll();
        hotelRepository.deleteAll();
        HotelEntity hotel = hotelRepository.save(new HotelEntity(null, "Test Hotel", "Test Address"));
        roomId = roomRepository.save(new RoomEntity(null, hotel.getId(), 101, true, 0)).getId();
    }

    @Test
    void confirmCreatesActiveOccupancy() {
        RoomAvailabilityDto result = roomService.confirmRoomAvailability(roomId, request(1L, "req-1", START, END));

        assertEquals(OccupancyStatus.ACTIVE, result.status());
        assertNotNull(result.occupancyId());
        assertEquals(roomId, result.roomId());
        assertEquals(1, occupancyRepository.count());
    }

    @Test
    void repeatedConfirmIsIdempotent() {
        RoomAvailabilityDto first = roomService.confirmRoomAvailability(roomId, request(1L, "req-1", START, END));
        RoomAvailabilityDto second = roomService.confirmRoomAvailability(roomId, request(1L, "req-1", START, END));

        assertEquals(first.occupancyId(), second.occupancyId());
        assertEquals(1, occupancyRepository.count());
    }

    @Test
    void confirmRejectsOverlappingDates() {
        roomService.confirmRoomAvailability(roomId, request(1L, "req-1", START, END));

        assertThrows(RoomDatesConflictException.class, () ->
                roomService.confirmRoomAvailability(roomId, request(2L, "req-2", START.plusHours(6), END.plusHours(6))));
    }

    @Test
    void releaseFreesSlotForAnotherBooking() {
        roomService.confirmRoomAvailability(roomId, request(1L, "req-1", START, END));

        RoomAvailabilityDto released = roomService.releaseRoom(roomId, new ReleaseRoomRequestDto(1L, "req-1"));
        assertEquals(OccupancyStatus.RELEASED, released.status());

        RoomAvailabilityDto rebooked = roomService.confirmRoomAvailability(roomId, request(2L, "req-2", START, END));
        assertEquals(OccupancyStatus.ACTIVE, rebooked.status());
    }

    @Test
    void availableRoomsExcludeActiveOccupancy() {
        assertEquals(1, roomService.getAvailableRooms(START, END).size());

        roomService.confirmRoomAvailability(roomId, request(1L, "req-1", START, END));

        assertTrue(roomService.getAvailableRooms(START, END).isEmpty());
    }

    @Test
    void statisticsCalculatesOccupiedDaysAndUtilization() {
        roomService.confirmRoomAvailability(roomId, request(1L, "req-stat", START, END));

        RoomStatisticsDto statistics = roomService.getStatistics(
                null, START.minusDays(1), END.plusDays(1));

        assertEquals(1, statistics.totalRooms());
        assertEquals(1, statistics.activeHolds());
        assertEquals(1.92, statistics.occupiedRoomDays(), 0.01);
        assertEquals(48.94, statistics.utilizationPercent(), 0.01);
    }

    @Test
    void concurrentConfirmAllowsOnlyOneActiveHold() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<RoomAvailabilityDto> first = executor.submit(() -> {
                start.await();
                return roomService.confirmRoomAvailability(roomId, request(1L, "req-a", START, END));
            });
            Future<RoomAvailabilityDto> second = executor.submit(() -> {
                start.await();
                return roomService.confirmRoomAvailability(roomId, request(2L, "req-b", START, END));
            });
            start.countDown();

            Object firstResult = resultOf(first);
            Object secondResult = resultOf(second);
            long successes = Stream.of(firstResult, secondResult)
                    .filter(RoomAvailabilityDto.class::isInstance)
                    .count();
            long conflicts = Stream.of(firstResult, secondResult)
                    .filter(RoomDatesConflictException.class::isInstance)
                    .count();

            assertEquals(1, successes);
            assertEquals(1, conflicts);
            assertEquals(1, occupancyRepository.count());
        } finally {
            executor.shutdownNow();
        }
    }

    private Object resultOf(Future<RoomAvailabilityDto> future) throws Exception {
        try {
            return future.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            return e.getCause();
        }
    }

    private ConfirmAvailabilityRequestDto request(Long bookingId, String requestId,
                                                  OffsetDateTime start, OffsetDateTime end) {
        return new ConfirmAvailabilityRequestDto(bookingId, requestId, start, end);
    }
}
