package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(title = "Данные пользователя при аутентификации", description = "Данные пользователя при запросе на аутентификацию")
public record UserAuthRequestDto(
        @Schema(description = "Электронная почта пользователя", example = "ex_user@mail.ru")
        @NotBlank String email,

        @Schema(description = "Пароль от учетной записи сервиса бронирований", example = "qwerty123")
        @NotBlank String password
) {
}
