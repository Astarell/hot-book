package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(title = "Освобождение временного слота", description = "Компенсирующий запрос на освобождение временного слота")
public record ReleaseRoomRequestDto(
        @Schema(description = "Идентификатор бронирования", example = "1")
        @NotNull Long bookingId,
        @Schema(description = "Уникальный идентификатор запроса", example = "1")
        @NotBlank @Size(max = 64) String requestId
) {
}
