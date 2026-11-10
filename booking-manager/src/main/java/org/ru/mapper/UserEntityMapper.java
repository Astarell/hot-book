package org.ru.mapper;

import org.mapstruct.Mapper;
import org.ru.model.dto.UserFullInfoDto;
import org.ru.model.entity.UserEntity;

@Mapper(componentModel = "spring")
public interface UserEntityMapper {
    UserFullInfoDto userEntityToDto(UserEntity userEntity);
}
