package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(title = "Информация об отеле", description = "Данные об отеле")
public record HotelDto(

        @Schema(description = "Идентификатор отеля", example = "1")
        Long id,

        @Schema(description = "Название отеля", example = "Отель 'Гранд Будапешт'")
        String name,

        @Schema(description = "Адрес отеля", example = "г. Москва, ул. Малая Калужская, д. 12")
        String address
) {
}
