package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(title = "Запрос на добавление номера", description = "Данные для добавления номера")
public record RoomCreateRequestDto(
        @Schema(description = "Идентификатор отеля", example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Идентификатор отеля должен быть указан")
        @Min(value = 1, message = "Идентификатор отеля должен быть положительным")
        Long hotelId,

        @Schema(description = "Числовой номер", example = "213",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Номер должен быть указан")
        @Min(value = 1, message = "Номер должен быть положительным")
        Integer number
) {
}
