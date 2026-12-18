package com.rolan.priceservice.dto;

import java.util.List;

public record PageResponse<PriceResponse>(
        List<com.rolan.priceservice.dto.PriceResponse> items,
        int page,
        int size,
        long totalElements,
        boolean hasNext) {
}
