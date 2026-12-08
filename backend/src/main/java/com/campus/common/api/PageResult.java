package com.campus.common.api;

import java.util.List;

public record PageResult<T>(List<T> items, long total, int page, int size) {
    public PageResult {
        items = List.copyOf(items);
        new PageQuery(page, size);
        if (total < 0 || items.size() > size || items.size() > total) {
            throw new IllegalArgumentException("Invalid pagination result");
        }
    }
    public static <T> PageResult<T> of(List<T> items, long total, PageQuery query) {
        return new PageResult<>(items, total, query.page(), query.size());
    }
    public long totalPages() { return total / size + (total % size == 0 ? 0 : 1); }
}
