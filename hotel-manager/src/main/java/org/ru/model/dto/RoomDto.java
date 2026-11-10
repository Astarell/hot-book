package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(title = "Номер", description = "Данные о номере")
public record RoomDto(
        @Schema(description = "Идентификатор номера", example = "1")
        Long id,

        @Schema(description = "Идентификатор отеля", example = "1")
        Long hotelId,

        @Schema(description = "Числовой номер", example = "213")
        Integer number,

        @Schema(description = "Доступность номера", example = "true")
        Boolean available,

        @Schema(description = "Количество бронирований", example = "1")
        Integer timesBooked
) {
}
