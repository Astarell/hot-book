package org.ru.rest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ru.client.HotelClient;
import org.ru.handler.exception.HotelCallException;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.entity.BookingEntity;
import org.ru.model.entity.UserEntity;
import org.ru.model.enums.BookingStatus;
import org.ru.model.enums.UserRole;
import org.ru.repository.BookingRepository;
import org.ru.repository.UserInfoRepository;
import org.ru.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class BookingControllerTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2030-01-10T14:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2030-01-12T12:00:00+03:00");
    private static final long ROOM_ID = 1L;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private UserInfoRepository userInfoRepository;

    @MockitoBean
    private HotelClient hotelClient;

    private UserEntity user;
    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        userInfoRepository.deleteAll();

        user = new UserEntity();
        user.setEmail("contract-user@mail.ru");
        user.setUsername("Contract User");
        user.setPassword("secret");
        user.setRoles(List.of(UserRole.ROLE_USER));
        user = userInfoRepository.save(user);

        userToken = jwtService.generateToken(String.valueOf(user.getId()), List.of("ROLE_USER"));
        adminToken = jwtService.generateToken("999", List.of("ROLE_ADMIN"));
    }

    @Test
    void requestWithoutTokenIsRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.traceId").exists());
    }

    @Test
    void adminCannotUseUserBookingApi() throws Exception {
        mockMvc.perform(get("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidDateRangeIsRejectedWith400() throws Exception {
        String body = bookingJson(ROOM_ID, END, START, "req-bad-dates", false);

        mockMvc.perform(post("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].message")
                        .value("Дата заселения должна быть раньше даты выселения"));
    }

    @Test
    void createsConfirmedBooking() throws Exception {
        when(hotelClient.confirm(eq(ROOM_ID), any()))
                .thenReturn(availability(ROOM_ID, "req-ok"));

        mockMvc.perform(post("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(ROOM_ID, START, END, "req-ok", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomId").value(ROOM_ID))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.requestId").value("req-ok"));
    }

    @Test
    void remoteConflictCancelsBookingAndReturns409() throws Exception {
        when(hotelClient.confirm(eq(ROOM_ID), any()))
                .thenThrow(new HotelCallException("confirm", HttpStatus.CONFLICT, "dates busy", null));

        mockMvc.perform(post("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(ROOM_ID, START, END, "req-conflict", false)))
                .andExpect(status().isConflict());

        assertEquals(BookingStatus.CANCELLED, bookingRepository.findAll().getFirst().getStatus());
    }

    @Test
    void returnsPagedBookingsFilteredByStatus() throws Exception {
        saveBooking(BookingStatus.CONFIRMED, "page-1");
        saveBooking(BookingStatus.CONFIRMED, "page-2");
        saveBooking(BookingStatus.CANCELLED, "page-3");

        mockMvc.perform(get("/api/bookings")
                        .param("page", "0")
                        .param("size", "1")
                        .param("status", "CONFIRMED")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    private void saveBooking(BookingStatus status, String requestId) {
        BookingEntity booking = new BookingEntity();
        booking.setUserId(user.getId());
        booking.setRoomId(ROOM_ID);
        booking.setStartDate(START);
        booking.setEndDate(END);
        booking.setStatus(status);
        booking.setRequestId(requestId);
        bookingRepository.save(booking);
    }

    private String bookingJson(Long roomId, OffsetDateTime start, OffsetDateTime end,
                               String requestId, boolean autoSelect) {
        return """
                {"roomId":%s,"autoSelect":%s,"startDate":"%s","endDate":"%s","requestId":"%s"}
                """.formatted(roomId, autoSelect, start, end, requestId);
    }

    private RoomAvailabilityDto availability(Long roomId, String requestId) {
        return new RoomAvailabilityDto(10L, roomId, 1L, requestId, "ACTIVE", START, END);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
