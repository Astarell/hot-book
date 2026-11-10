package org.ru.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ru.client.HotelClient;
import org.ru.handler.exception.HotelCallException;
import org.ru.handler.exception.HotelServiceUnavailableException;
import org.ru.handler.exception.RoomUnavailableException;
import org.ru.model.dto.AvailableRoomDto;
import org.ru.model.dto.BookingInfoDto;
import org.ru.model.dto.ConfirmAvailabilityRequest;
import org.ru.model.dto.CreateBookingRequestDto;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.entity.BookingEntity;
import org.ru.model.entity.UserEntity;
import org.ru.model.enums.BookingStatus;
import org.ru.model.enums.UserRole;
import org.ru.repository.BookingRepository;
import org.ru.repository.UserInfoRepository;
import org.ru.util.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.SocketTimeoutException;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = "eureka.client.enabled=false")
class BookingServiceTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2030-01-10T14:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2030-01-12T12:00:00+03:00");
    private static final long ROOM_ID = 1L;

    @MockitoBean
    private HotelClient hotelClient;
    @MockitoBean
    private SecurityUtils securityUtils;

    @Autowired
    private BookingService bookingService;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private UserInfoRepository userInfoRepository;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        userInfoRepository.deleteAll();

        UserEntity user = new UserEntity();
        user.setEmail("test@mail.ru");
        user.setUsername("Test User");
        user.setPassword("secret");
        user.setRoles(List.of(UserRole.ROLE_USER));
        user = userInfoRepository.save(user);

        when(securityUtils.getCurrentUserId()).thenReturn(user.getId());
    }

    @Test
    void createsConfirmedBooking() {
        when(hotelClient.confirm(eq(ROOM_ID), any(ConfirmAvailabilityRequest.class)))
                .thenReturn(availability(ROOM_ID, "req-1"));

        BookingInfoDto result = bookingService.createBooking(dto(ROOM_ID, false, "req-1"));

        assertEquals(BookingStatus.CONFIRMED, result.status());
        assertEquals(ROOM_ID, result.roomId());
    }

    @Test
    void remoteConflictCancelsBookingWithoutRelease() {
        when(hotelClient.confirm(eq(ROOM_ID), any(ConfirmAvailabilityRequest.class)))
                .thenThrow(new HotelCallException("confirm", HttpStatus.CONFLICT, "dates busy", null));

        assertThrows(RoomUnavailableException.class,
                () -> bookingService.createBooking(dto(ROOM_ID, false, "req-2")));

        assertEquals(BookingStatus.CANCELLED, onlyBooking().getStatus());
        verify(hotelClient, never()).release(anyLong(), any());
    }

    @Test
    void timeoutCancelsBookingAndCompensates() {
        when(hotelClient.confirm(eq(ROOM_ID), any(ConfirmAvailabilityRequest.class)))
                .thenThrow(new HotelCallException("confirm", null, "Read timed out", new SocketTimeoutException()));

        assertThrows(HotelServiceUnavailableException.class,
                () -> bookingService.createBooking(dto(ROOM_ID, false, "req-3")));

        assertEquals(BookingStatus.CANCELLED, onlyBooking().getStatus());
        verify(hotelClient).release(eq(ROOM_ID), any());
    }

    @Test
    void repeatedDeliveryReturnsExistingBooking() {
        when(hotelClient.confirm(eq(ROOM_ID), any(ConfirmAvailabilityRequest.class)))
                .thenReturn(availability(ROOM_ID, "req-4"));

        BookingInfoDto first = bookingService.createBooking(dto(ROOM_ID, false, "req-4"));
        BookingInfoDto second = bookingService.createBooking(dto(ROOM_ID, false, "req-4"));

        assertEquals(first.id(), second.id());
        verify(hotelClient, times(1)).confirm(anyLong(), any());
    }

    @Test
    void autoSelectPicksFreeRoomFromHotelService() {
        when(hotelClient.findAvailableRooms(START, END))
                .thenReturn(List.of(new AvailableRoomDto(7L, 1L, 101, 0)));
        when(hotelClient.confirm(eq(7L), any(ConfirmAvailabilityRequest.class)))
                .thenReturn(availability(7L, "req-5"));

        BookingInfoDto first = bookingService.createBooking(dto(null, true, "req-5"));
        BookingInfoDto replay = bookingService.createBooking(dto(null, true, "req-5"));

        assertEquals(7L, first.roomId());
        assertEquals(BookingStatus.CONFIRMED, first.status());
        assertEquals(first.id(), replay.id());
        verify(hotelClient, times(1)).findAvailableRooms(START, END);
    }

    @Test
    void autoSelectFailsWhenNoRoomsAvailable() {
        when(hotelClient.findAvailableRooms(START, END)).thenReturn(List.of());

        assertThrows(RoomUnavailableException.class,
                () -> bookingService.createBooking(dto(null, true, "req-6")));

        assertEquals(0, bookingRepository.count());
    }

    private CreateBookingRequestDto dto(Long roomId, boolean autoSelect, String requestId) {
        return new CreateBookingRequestDto(roomId, autoSelect, START, END, requestId);
    }

    private RoomAvailabilityDto availability(Long roomId, String requestId) {
        return new RoomAvailabilityDto(10L, roomId, 1L, requestId, "ACTIVE", START, END);
    }

    private BookingEntity onlyBooking() {
        List<BookingEntity> bookings = bookingRepository.findAll();
        assertEquals(1, bookings.size());
        return bookings.getFirst();
    }
}
