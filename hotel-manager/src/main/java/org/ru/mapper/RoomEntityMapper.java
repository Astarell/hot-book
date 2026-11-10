package org.ru.mapper;

import org.mapstruct.Mapper;
import org.ru.model.dto.RoomDto;
import org.ru.model.entity.RoomEntity;

@Mapper(componentModel = "spring")
public interface RoomEntityMapper {
    RoomDto roomEntityToDto(RoomEntity roomEntity);
}
