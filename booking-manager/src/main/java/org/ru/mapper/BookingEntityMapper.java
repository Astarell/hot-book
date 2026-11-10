package org.ru.mapper;

import org.mapstruct.Mapper;
import org.ru.model.dto.BookingInfoDto;
import org.ru.model.entity.BookingEntity;

@Mapper(componentModel = "spring")
public interface BookingEntityMapper {
    BookingInfoDto bookingEntityToDto(BookingEntity bookingEntity);
}
