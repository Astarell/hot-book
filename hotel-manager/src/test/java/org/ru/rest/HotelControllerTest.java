package org.ru.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ru.model.entity.HotelEntity;
import org.ru.model.entity.RoomEntity;
import org.ru.repository.HotelRepository;
import org.ru.repository.RoomOccupancyRepository;
import org.ru.repository.RoomRepository;
import org.ru.support.TestTokens;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.OffsetDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class HotelControllerTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2030-01-10T14:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2030-01-12T12:00:00+03:00");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private HotelRepository hotelRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private RoomOccupancyRepository occupancyRepository;

    private String adminToken;
    private String userToken;
    private String serviceToken;

    @BeforeEach
    void setUp() {
        occupancyRepository.deleteAll();
        roomRepository.deleteAll();
        hotelRepository.deleteAll();

        adminToken = TestTokens.token("1", "ROLE_ADMIN");
        userToken = TestTokens.token("2", "ROLE_USER");
        serviceToken = TestTokens.token("booking-manager", "ROLE_SERVICE");
    }

    @Test
    void requestWithoutTokenIsRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/rooms"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.traceId").exists());
    }

    @Test
    void userCannotCreateHotel() throws Exception {
        mockMvc.perform(post("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(hotelJson("Тестовый отель", "г. Москва, ул. Ленина, 1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCreatesHotelAndRoom() throws Exception {
        MvcResult hotelResult = mockMvc.perform(post("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(hotelJson("Тестовый отель", "г. Москва, ул. Ленина, 1")))
                .andExpect(status().isCreated())
                .andReturn();
        long hotelId = objectMapper.readTree(hotelResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hotelId":%d,"number":555}
                                """.formatted(hotelId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hotelId").value(hotelId))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void statisticsIsForbiddenForUserAndAvailableForAdmin() throws Exception {
        createHotelAndRoom();

        mockMvc.perform(get("/api/rooms/statistics")
                        .param("from", START.toString())
                        .param("to", END.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rooms/statistics")
                        .param("from", START.toString())
                        .param("to", END.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRooms").value(1));
    }

    @Test
    void internalConfirmRejectsInvalidPeriodWith400() throws Exception {
        long roomId = createHotelAndRoom();

        mockMvc.perform(post("/api/rooms/{id}/confirm-availability", roomId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(serviceToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookingId":1,"requestId":"bad-period","startDate":"%s","endDate":"%s"}
                                """.formatted(END, START)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Дата заселения должна быть раньше даты выселения"));
    }

    private long createHotelAndRoom() {
        HotelEntity hotel = hotelRepository.save(new HotelEntity(null, "Тестовый отель", "Москва"));
        return roomRepository.save(new RoomEntity(null, hotel.getId(), 101, true, 0)).getId();
    }

    private String hotelJson(String name, String address) {
        return """
                {"name":"%s","address":"%s"}
                """.formatted(name, address);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
