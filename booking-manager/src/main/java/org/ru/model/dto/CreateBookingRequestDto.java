package org.ru.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

@Schema(title = "Запрос на создание бронирования", description = "Данные для создания бронирования")
public record CreateBookingRequestDto(

        @Schema(description = "Идентификатор номера (обязателен, если autoSelect = false)", example = "1")
        Long roomId,

        @Schema(description = "Включение автоподбора номера", example = "true",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Признак автоподбора номера должен быть указан")
        Boolean autoSelect,

        @Schema(description = "Время заселения", example = "2026-11-08T17:50:00+03:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Дата заселения должна быть указана")
        @FutureOrPresent(message = "Дата заселения не может быть в прошлом")
        OffsetDateTime startDate,

        @Schema(description = "Время выселения", example = "2026-11-09T17:50:00+03:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Дата выселения должна быть указана")
        OffsetDateTime endDate,

        @Schema(description = "Идемпотентный ключ запроса (UUID). Если не указан - генерируется сервером.",
                example = "6f1c2a9e-4b6a-4b0e-9d3a-2f5c1e7d8a90")
        @Size(max = 64, message = "Идентификатор запроса не должен превышать 64 символа")
        String requestId
) {

    @JsonIgnore
    @AssertTrue(message = "Идентификатор номера обязателен, если автоподбор отключен")
    public boolean isRoomIdValid() {
        return Boolean.TRUE.equals(autoSelect) || roomId != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Дата заселения должна быть раньше даты выселения")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || startDate.isBefore(endDate);
    }
}
