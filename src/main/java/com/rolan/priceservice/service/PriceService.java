package com.rolan.priceservice.service;

import com.rolan.priceservice.config.BinanceProperties;
import com.rolan.priceservice.dto.AveragePriceResponse;
import com.rolan.priceservice.dto.PriceResponse;
import com.rolan.priceservice.entity.Price;
import com.rolan.priceservice.exception.PriceNotFoundException;
import com.rolan.priceservice.repository.PriceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class PriceService {

    private static final int PRICE_SCALE = 8;

    private final PriceRepository priceRepository;
    private final BinanceProperties properties;

    public PriceResponse getLatest() {
        Price price = priceRepository.findFirstBySymbolOrderByFetchedAtDesc(properties.symbol())
                .orElseThrow(() -> new PriceNotFoundException("No prices saved yet"));

        return new PriceResponse(
                price.getSymbol(),
                price.getPrice(),
                price.getFetchedAt().truncatedTo(ChronoUnit.SECONDS));
    }

    public AveragePriceResponse getAveragePrice(Instant from, Instant to) {
        validatePeriod(from, to);

        BigDecimal averagePrice = priceRepository.findAveragePrice(properties.symbol(), from, to);
        if (averagePrice == null) {
            throw new PriceNotFoundException("No prices found in requested period");
        }

        return new AveragePriceResponse(averagePrice.setScale(PRICE_SCALE, RoundingMode.HALF_UP));
    }

    private void validatePeriod(Instant from, Instant to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }
    }
}
