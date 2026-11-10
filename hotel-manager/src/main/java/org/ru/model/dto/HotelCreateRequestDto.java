package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(title = "Запрос на добавление отеля", description = "Данные для добавления отеля")
public record HotelCreateRequestDto(

        @Schema(description = "Название отеля", example = "Отель 'Гранд Будапешт'",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Название отеля не должно быть пустым")
        @Size(max = 255, message = "Название отеля не должно превышать 255 символов")
        @Pattern(
                regexp = "^[\\p{L}\\p{N}\\s'.-]+$",
                message = "Название отеля может содержать буквы, цифры, пробелы и символы ' . -"
        )
        String name,

        @Schema(description = "Адрес отеля", example = "г. Москва, ул. Малая Калужская, д. 12",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Адрес отеля не должен быть пустым")
        @Size(max = 500, message = "Адрес отеля не должен превышать 500 символов")
        @Pattern(
                regexp = "^[\\p{L}\\p{N}\\s.,/()#№-]+$",
                message = "Адрес отеля может содержать буквы, цифры, пробелы и символы . , / ( ) # № -"
        )
        String address
) {
}
