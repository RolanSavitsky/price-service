package com.rolan.priceservice.service;

import com.rolan.priceservice.config.BinanceProperties;
import com.rolan.priceservice.constant.Constants;
import com.rolan.priceservice.dto.AveragePriceResponse;
import com.rolan.priceservice.dto.PageResponse;
import com.rolan.priceservice.dto.PriceResponse;
import com.rolan.priceservice.dto.Trend;
import com.rolan.priceservice.dto.TrendResponse;
import com.rolan.priceservice.entity.Price;
import com.rolan.priceservice.exception.InvalidPeriodException;
import com.rolan.priceservice.exception.PriceNotFoundException;
import com.rolan.priceservice.repository.PriceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PriceService {

    private final PriceRepository priceRepository;
    private final BinanceProperties properties;

    public PriceResponse getLatest() {
        Price price = priceRepository.findFirstBySymbolOrderByFetchedAtDesc(properties.symbol())
                .orElseThrow(() -> new PriceNotFoundException(Constants.NO_PRICES_FOUND));

        return toPriceResponse(price);
    }

    public AveragePriceResponse getAveragePrice(Instant from, Instant to) {
        validatePeriod(from, to);

        BigDecimal averagePrice = priceRepository.findAveragePrice(properties.symbol(), from, to);
        if (averagePrice == null) {
            throw new PriceNotFoundException(Constants.NO_PRICES_FOUND);
        }

        return new AveragePriceResponse(averagePrice.setScale(Constants.PRICE_SCALE, RoundingMode.HALF_UP));
    }

    public PageResponse<PriceResponse> getPrices(Instant from, Instant to, int page, int size) {
        validatePeriod(from, to);

        Pageable pageable = PageRequest.of(page, size, Sort.by("fetchedAt"));

        Page<Price> result = priceRepository.findBySymbolAndFetchedAtBetween(properties.symbol(), from, to, pageable);

        List<PriceResponse> items = result.getContent().stream()
                .map(this::toPriceResponse)
                .toList();

        return new PageResponse<>(items, page, size, result.getTotalElements(), result.hasNext());
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ, readOnly = true)
    public TrendResponse getTrend(Instant from, Instant to) {
        validatePeriod(from, to);

        String symbol = properties.symbol();

        Price first = priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(symbol, from, to)
                .orElseThrow(() -> new PriceNotFoundException(Constants.NO_PRICES_FOUND));

        Price last = priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(symbol, from, to)
                .orElseThrow(() -> new PriceNotFoundException(Constants.NO_PRICES_FOUND));

        int comparison = last.getPrice().compareTo(first.getPrice());

        Trend trend;
        if (comparison > 0) {
            trend = Trend.UPWARD;
        } else if (comparison < 0) {
            trend = Trend.DOWNWARD;
        } else {
            trend = Trend.FLAT;
        }

        return new TrendResponse(symbol, from, to, trend);
    }

    private void validatePeriod(Instant from, Instant to) {
        if (from.isAfter(to)) {
            throw new InvalidPeriodException("'from' must not be after 'to'");
        }
    }

    private PriceResponse toPriceResponse(Price price) {
        return new PriceResponse(price.getSymbol(), price.getPrice(), price.getFetchedAt());
    }
}
