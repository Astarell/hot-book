package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.ru.model.enums.OccupancyStatus;

import java.time.OffsetDateTime;

@Schema(title = "Информация о доступности номера", description = "Данные о доступности номера")
public record RoomAvailabilityDto(
        @Schema(description = "Идентификатор временного слота", example = "1")
        Long occupancyId,
        @Schema(description = "Идентификатор номера", example = "1")
        Long roomId,
        @Schema(description = "Идентификатор бронирования", example = "1")
        Long bookingId,
        @Schema(description = "Уникальный идентификатор запроса", example = "1")
        String requestId,
        @Schema(description = "Статус занятости временного слота", example = "1")
        OccupancyStatus status,
        @Schema(description = "Время заселения", example = "2026-11-08T17:50:00+03:00")
        OffsetDateTime startDate,
        @Schema(description = "Время выселения", example = "2026-11-09T17:50:00+03:00")
        OffsetDateTime endDate
) {
}
