package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(title = "Свободный номер", description = "Краткие данные о номере, доступном на выбранные даты")
public record AvailableRoomDto(
        @Schema(description = "Идентификатор номера", example = "1")
        Long id,

        @Schema(description = "Идентификатор отеля", example = "1")
        Long hotelId,

        @Schema(description = "Числовой номер", example = "213")
        Integer number,

        @Schema(description = "Количество бронирований", example = "0")
        Integer timesBooked
) {
}
