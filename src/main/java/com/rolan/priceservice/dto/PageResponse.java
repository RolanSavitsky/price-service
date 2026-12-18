package com.rolan.priceservice.dto;

import java.util.List;

public record PageResponse<PriceResponse>(
        List<PriceResponse> items,
        int page,
        int size,
        long totalElements,
        boolean hasNext) {
}
