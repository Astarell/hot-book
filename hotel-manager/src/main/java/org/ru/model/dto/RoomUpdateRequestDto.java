package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;

@Schema(title = "Запрос на изменение номера", description = "Изменяемые поля номера")
public record RoomUpdateRequestDto(
        @Schema(description = "Новый числовой номер", example = "214")
        @Min(value = 1, message = "Номер должен быть положительным")
        Integer number,

        @Schema(description = "Номер доступен для бронирования", example = "false")
        Boolean available
) {
}
