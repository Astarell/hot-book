package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(title = "Статистика загруженности", description = "Аналитика загруженности номеров за период")
public record RoomStatisticsDto(
        @Schema(description = "Идентификатор отеля (null - по всем отелям)", example = "1")
        Long hotelId,

        @Schema(description = "Начало периода", example = "2030-01-01T00:00:00+03:00")
        OffsetDateTime from,

        @Schema(description = "Конец периода", example = "2030-02-01T00:00:00+03:00")
        OffsetDateTime to,

        @Schema(description = "Количество номеров в выборке", example = "10")
        long totalRooms,

        @Schema(description = "Количество активных блокировок в периоде", example = "7")
        long activeHolds,

        @Schema(description = "Суммарно занято номеро-дней", example = "21.5")
        double occupiedRoomDays,

        @Schema(description = "Средняя загруженность, %", example = "69.35")
        double utilizationPercent,

        @Schema(description = "Детализация по номерам")
        List<RoomUtilizationDto> rooms
) {
}
