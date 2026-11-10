package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.ru.model.enums.UserRole;

import java.util.List;

@Schema(title = "Данные пользователя", description = "Информация о пользователе")
public record UserFullInfoDto(
        @Schema(description = "Идентификатор пользователя", example = "1")
        Long id,

        @Schema(description = "Электронная почта пользователя", example = "ex_user@mail.ru")
        String email,

        @Schema(description = "Имя пользователя", example = "Bob Bobov")
        String username,

        @Schema(description = "Роли пользователя", example = "[\"ROLE_USER\"]")
        List<UserRole> roles) {
}
