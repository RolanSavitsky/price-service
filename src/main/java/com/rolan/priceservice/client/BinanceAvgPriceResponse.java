package com.rolan.priceservice.client;

import java.math.BigDecimal;

public record BinanceAvgPriceResponse(BigDecimal price) {
}