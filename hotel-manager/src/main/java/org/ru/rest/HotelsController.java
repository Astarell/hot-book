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
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ru.handler.ErrorResponseInfo;
import org.ru.model.dto.HotelCreateRequestDto;
import org.ru.model.dto.HotelDto;
import org.ru.service.HotelService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@Validated
@RestController
@SecurityRequirement(name = "JwtBearer")
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
@Tag(name = "Операции с отелями",
        description = "Эндпоинты для управления отелями")
public class HotelsController {

    private final HotelService hotelService;

    @PostMapping
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @Operation(summary = "Добавление отеля")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Успешное добавление",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = HotelDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<HotelDto> saveHotel(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные для добавления отеля", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = HotelCreateRequestDto.class),
                            examples = @ExampleObject(value = "{ \"name\": \"Отель 'Гранд Будапешт'\"," +
                                    "\"address\": \"г. Москва, ул. Малая Калужская, д. 12\"}")))
            @Valid @RequestBody HotelCreateRequestDto hotelCreateRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(hotelService.saveHotel(hotelCreateRequestDto));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_USER')")
    @Operation(summary = "Получение списка отелей",
            description = "Поддерживает необязательный фильтр по части названия")
    public ResponseEntity<List<HotelDto>> getHotels(
            @RequestParam(value = "name", required = false) String name) {
        return ResponseEntity.ok(hotelService.getHotels(name));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_USER')")
    @Operation(summary = "Получение отеля по идентификатору")
    public ResponseEntity<HotelDto> getHotel(@PathVariable(name = "id") @Min(1) Long id) {
        return ResponseEntity.ok(hotelService.getHotel(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @Operation(summary = "Изменение отеля")
    public ResponseEntity<HotelDto> updateHotel(
            @PathVariable(name = "id") @Min(1) Long id,
            @Valid @RequestBody HotelCreateRequestDto hotelCreateRequestDto) {
        return ResponseEntity.ok(hotelService.updateHotel(id, hotelCreateRequestDto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удаление отеля вместе с номерами")
    public void deleteHotel(@PathVariable(name = "id") @Min(1) Long id) {
        hotelService.deleteHotel(id);
    }
}
