package com.hetanshi.splitwise.common;

import java.util.List;

/**
 * One page of results. Our own small DTO instead of returning Spring's Page directly,
 * so the JSON shape is stable and documented.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
