package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

@Schema(title = "Подтверждение временного слота", description = "Запрос на подтверждение временного слота")
public record ConfirmAvailabilityRequestDto(
        @Schema(description = "Идентификатор бронирования", example = "1")
        @NotNull Long bookingId,
        @Schema(description = "Уникальный идентификатор запроса", example = "1")
        @NotBlank @Size(max = 64) String requestId,
        @Schema(description = "Время заселения", example = "2026-11-08T17:50:00+03:00")
        @NotNull OffsetDateTime startDate,
        @Schema(description = "Время выселения", example = "2026-11-09T17:50:00+03:00")
        @NotNull OffsetDateTime endDate
) {
}
