package org.ru.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(title = "Ответ об успешном аутентификации от сервера", description = "Токен и сообщение от сервера")
public record AuthInfoDto(
        @Schema(description = "Сообщение от сервера", example = "Успешная регистрация/аутентификация")
        String message,

        @Schema(description = "Токен пользователя", example = "q1eryETFb...")
        String token
) {
}
