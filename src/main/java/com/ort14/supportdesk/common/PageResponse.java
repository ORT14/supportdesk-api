package com.ort14.supportdesk.common;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Respuesta paginada con un formato estable, independiente de la serialización interna de Spring Data.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
