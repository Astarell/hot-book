package org.ru.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

@Schema(title = "Страница результатов", description = "Постраничная выдача")
public record PageDto<T>(
        @Schema(description = "Элементы текущей страницы")
        List<T> content,
        @Schema(description = "Номер страницы (с нуля)", example = "0")
        int page,
        @Schema(description = "Размер страницы", example = "10")
        int size,
        @Schema(description = "Общее количество элементов", example = "42")
        long totalElements,
        @Schema(description = "Общее количество страниц", example = "5")
        int totalPages,
        @Schema(description = "Есть ли следующая страница", example = "true")
        boolean hasNext
) {

    public static <T, R> PageDto<R> from(Page<T> page, Function<T, R> mapper) {
        return new PageDto<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext());
    }
}
