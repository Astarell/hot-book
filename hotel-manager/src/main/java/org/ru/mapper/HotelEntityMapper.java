package org.ru.mapper;

import org.mapstruct.Mapper;
import org.ru.model.dto.HotelDto;
import org.ru.model.entity.HotelEntity;

@Mapper(componentModel = "spring")
public interface HotelEntityMapper {
    HotelDto hotelEntityToDto(HotelEntity hotelEntity);
}
