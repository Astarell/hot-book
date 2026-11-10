package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import org.ru.model.enums.UserRole;

import java.util.List;

@Schema(title = "Данные для обновления информации о пользователе", description = "Тело запроса для обновления данных пользователя")
public record UserPatchRequestDto(
        @Schema(description = "Электронная почта пользователя",
                example = "ex_user@mail.ru",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Email не должен быть пустым")
        @Email(
                regexp = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$",
                message = "Пожалуйста, укажите корректный формат email"
        )
        String email,

        @Schema(description = "Имя пользователя",
                example = "Bob Bobov",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(min = 2, max = 50, message = "Имя пользователя должно быть от 2 до 50 символов")
        @Pattern(
                regexp = "^[a-zA-Zа-яА-ЯёЁ\\s-]+$",
                message = "Имя пользователя может содержать только буквы, пробелы и дефисы"
        )
        String username,

        @Schema(description = "Пароль от учетной записи сервиса бронирований",
                example = "qwerty123",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(min = 6, max = 20, message = "Пароль должен быть от 6 до 20 символов")
        @Pattern(
                regexp = "^[a-zA-Z0-9]+$",
                message = "Пароль может содержать только латинские буквы и цифры"
        )
        String password,

        @Schema(description = "Роли пользователя",
                example = "ROLE_USER",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        List<UserRole> roles) {
}
