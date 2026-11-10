package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.ru.model.enums.BookingStatus;

import java.time.OffsetDateTime;

@Schema(title = "Бронирование", description = "Данные о бронировании")
public record BookingInfoDto(
        @Schema(description = "Идентификатор бронирования", example = "1")
        Long id,

        @Schema(description = "Идентификатор номера", example = "1")
        Long roomId,

        @Schema(description = "Время заселения", example = "2026-11-08T17:50:00+03:00")
        OffsetDateTime startDate,

        @Schema(description = "Время выселения", example = "2026-11-09T17:50:00+03:00")
        OffsetDateTime endDate,

        @Schema(description = "Статус бронирования", example = "PENDING")
        BookingStatus status,

        @Schema(description = "Идемпотентный ключ запроса", example = "6f1c2a9e-4b6a-4b0e-9d3a-2f5c1e7d8a90")
        String requestId,

        @Schema(description = "Время создания", example = "2026-11-01T10:15:30+03:00")
        OffsetDateTime createdAt
) {
}
