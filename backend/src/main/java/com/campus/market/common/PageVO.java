package com.campus.market.common;

import java.util.List;

/**
 * Stable pagination response independent of persistence framework classes.
 */
public record PageVO<T>(List<T> records, long total, long page, long size, long pages) {

    public static <T> PageVO<T> of(List<T> records, long total, long page, long size) {
        long pages = total == 0 ? 0 : (total + size - 1) / size;
        return new PageVO<>(records, total, page, size, pages);
    }
}

