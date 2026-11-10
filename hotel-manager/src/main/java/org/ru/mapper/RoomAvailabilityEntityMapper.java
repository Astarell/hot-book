package org.ru.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.model.entity.RoomOccupancyEntity;

@Mapper(componentModel = "spring")
public interface RoomAvailabilityEntityMapper {

    @Mapping(target = "occupancyId", source = "id")
    RoomAvailabilityDto roomAvailabilityEntityToDto(RoomOccupancyEntity roomOccupancyEntity);
}
