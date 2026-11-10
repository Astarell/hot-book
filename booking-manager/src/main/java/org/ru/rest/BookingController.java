package org.ru.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ru.handler.ErrorResponseInfo;
import org.ru.model.dto.BookingInfoDto;
import org.ru.model.dto.CreateBookingRequestDto;
import org.ru.model.dto.PageDto;
import org.ru.model.enums.BookingStatus;
import org.ru.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@PreAuthorize("hasRole('ROLE_USER')")
@SecurityRequirement(name = "JwtBearer")
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Операции с бронированиями",
        description = "Эндпоинты для управления бронированиями пользователями")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    @Operation(summary = "Создание бронирования")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Успешное создание",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = BookingInfoDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<BookingInfoDto> createBooking(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные для создания бронирования", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CreateBookingRequestDto.class),
                            examples = @ExampleObject(value = "{ \"autoSelect\": true," +
                                    "\"startDate\": \"2026-11-08T17:50:00+03:00\"," +
                                    "\"endDate\": \"2026-11-09T17:50:00+03:00\"}")))
            @Valid @RequestBody CreateBookingRequestDto createBookingRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(createBookingRequestDto));
    }

    @GetMapping
    @Operation(summary = "Получение списка бронирований",
            description = "Постраничный список бронирований текущего пользователя с фильтром по статусу")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешное получение списка",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = PageDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<PageDto<BookingInfoDto>> getBookings(
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(value = "status", required = false) BookingStatus status) {
        return ResponseEntity.ok(bookingService.getBookings(page, size, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получение бронирования по идентификатору")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешное получение бронирования",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = BookingInfoDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<BookingInfoDto> getBookingById(@PathVariable(name = "id") @Min(1) Long id) {
        return ResponseEntity.ok(bookingService.getBookingById(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удаление бронирования по идентификатору")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Успешное удаление бронирования"),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public void deleteBookingById(@PathVariable(name = "id") @Min(1) Long id) {
        bookingService.deleteBookingById(id);
    }
}
