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
import org.ru.model.dto.ConfirmAvailabilityRequestDto;
import org.ru.model.dto.ReleaseRoomRequestDto;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.dto.RoomCreateRequestDto;
import org.ru.model.dto.RoomDto;
import org.ru.model.dto.RoomStatisticsDto;
import org.ru.model.dto.RoomUpdateRequestDto;
import org.ru.service.RoomService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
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

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Validated
@RestController
@SecurityRequirement(name = "JwtBearer")
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Операции с номерами",
        description = "Эндпоинты для управления номерами и аналитики загруженности")
public class RoomsController {

    private final RoomService roomService;

    @PostMapping
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @Operation(summary = "Добавление номера в отель")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Успешное добавление",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = RoomDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "404", description = "Отель не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<RoomDto> saveRoom(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные для добавления номера", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = RoomCreateRequestDto.class),
                            examples = @ExampleObject(value = "{ \"hotelId\": 1, \"number\": 213 }")))
            @Valid @RequestBody RoomCreateRequestDto roomCreateRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomService.saveRoom(roomCreateRequestDto));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_USER')")
    @Operation(summary = "Получение списка номеров",
            description = "Фильтры по отелю и доступности, сортировка по полям")
    public ResponseEntity<List<RoomDto>> getRooms(
            @RequestParam(value = "hotelId", required = false) Long hotelId,
            @RequestParam(value = "available", required = false) Boolean available,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(roomService.getRooms(hotelId, available, sortBy, sortDir));
    }

    @GetMapping("/recommended")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_USER')")
    @Operation(summary = "Получение списка рекомендованных номеров",
            description = "Сортировка по возрастанию times_booked, затем по id")
    public ResponseEntity<List<RoomDto>> getRecommendedRooms() {
        return ResponseEntity.ok(roomService.getRecommendedRooms());
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @Operation(summary = "Статистика загруженности номеров за период")
    public ResponseEntity<RoomStatisticsDto> getStatistics(
            @RequestParam(value = "hotelId", required = false) Long hotelId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        return ResponseEntity.ok(roomService.getStatistics(hotelId, from, to));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_USER')")
    @Operation(summary = "Получение номера по идентификатору")
    public ResponseEntity<RoomDto> getRoom(@PathVariable(name = "id") @Min(1) Long id) {
        return ResponseEntity.ok(roomService.getRoom(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @Operation(summary = "Изменение номера")
    public ResponseEntity<RoomDto> updateRoom(
            @PathVariable(name = "id") @Min(1) Long id,
            @Valid @RequestBody RoomUpdateRequestDto request) {
        return ResponseEntity.ok(roomService.updateRoom(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удаление номера")
    public void deleteRoom(@PathVariable(name = "id") @Min(1) Long id) {
        roomService.deleteRoom(id);
    }

    @GetMapping("/available")
    @PreAuthorize("hasAuthority('ROLE_SERVICE')")
    @Operation(summary = "Подбор свободных номеров на указанные даты (internal)")
    public ResponseEntity<List<RoomDto>> getAvailableRooms(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endDate) {
        return ResponseEntity.ok(roomService.getAvailableRooms(startDate, endDate));
    }

    @PostMapping("/{id}/confirm-availability")
    @PreAuthorize("hasAuthority('ROLE_SERVICE')")
    @Operation(summary = "Подтверждение доступности номера на указанные даты (internal)")
    public ResponseEntity<RoomAvailabilityDto> confirmRoomAvailability(
            @NonNull @Min(1) @PathVariable(name = "id") Long id,
            @RequestBody @Valid ConfirmAvailabilityRequestDto availabilityRequest) {
        return ResponseEntity.ok(roomService.confirmRoomAvailability(id, availabilityRequest));
    }

    @PostMapping("/{id}/release")
    @PreAuthorize("hasAuthority('ROLE_SERVICE')")
    @Operation(summary = "Снятие временной блокировки номера (компенсация, internal)")
    public ResponseEntity<RoomAvailabilityDto> releaseRoom(
            @NonNull @Min(1) @PathVariable(name = "id") Long id,
            @RequestBody @Valid ReleaseRoomRequestDto releaseRequest) {
        RoomAvailabilityDto result = roomService.releaseRoom(id, releaseRequest);
        return result == null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(result);
    }
}
