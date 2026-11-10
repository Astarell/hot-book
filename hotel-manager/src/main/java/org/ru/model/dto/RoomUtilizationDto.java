package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(title = "Загруженность номера", description = "Аналитика по одному номеру за период")
public record RoomUtilizationDto(
        @Schema(description = "Идентификатор номера", example = "1")
        Long roomId,

        @Schema(description = "Числовой номер", example = "101")
        Integer number,

        @Schema(description = "Количество активных блокировок в периоде", example = "2")
        long activeHolds,

        @Schema(description = "Суммарно занято дней", example = "4.5")
        double occupiedDays,

        @Schema(description = "Загруженность номера, %", example = "75.0")
        double utilizationPercent
) {
}
