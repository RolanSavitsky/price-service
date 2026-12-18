package com.rolan.priceservice.service;

import com.rolan.priceservice.config.BinanceProperties;
import com.rolan.priceservice.dto.AveragePriceResponse;
import com.rolan.priceservice.dto.PageResponse;
import com.rolan.priceservice.dto.PriceResponse;
import com.rolan.priceservice.dto.Trend;
import com.rolan.priceservice.dto.TrendResponse;
import com.rolan.priceservice.entity.Price;
import com.rolan.priceservice.exception.InvalidPeriodException;
import com.rolan.priceservice.exception.PriceNotFoundException;
import com.rolan.priceservice.repository.PriceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PriceServiceTest {

    private static final String SYMBOL = "BNBUSDT";

    @Mock
    private PriceRepository priceRepository;

    private PriceService priceService;

    private final Instant from = Instant.parse("2026-12-01T00:00:00Z");
    private final Instant to = Instant.parse("2026-12-31T00:00:00Z");

    @BeforeEach
    void setUp() {
        BinanceProperties properties = new BinanceProperties(
                "https://api.binance.com",
                SYMBOL,
                Duration.ofSeconds(30),
                Duration.ofSeconds(2),
                Duration.ofSeconds(5));

        priceService = new PriceService(priceRepository, properties);
    }

    @Test
    void getLatest_whenPriceExists_returnResponse() {
        Instant fetchedAt = Instant.parse("2026-12-17T10:00:00Z");
        Price price = price("700.05", fetchedAt);

        when(priceRepository.findFirstBySymbolOrderByFetchedAtDesc(SYMBOL)).thenReturn(Optional.of(price));

        PriceResponse result = priceService.getLatest();

        assertEquals(SYMBOL, result.symbol());
        assertEquals(new BigDecimal("700.05"), result.price());
        assertEquals(fetchedAt, result.fetchedAt());
    }

    @Test
    void getLatest_whenNoPrices_throwsPriceNotFoundException() {
        when(priceRepository.findFirstBySymbolOrderByFetchedAtDesc(SYMBOL)).thenReturn(Optional.empty());

        assertThrows(PriceNotFoundException.class, () -> priceService.getLatest());
    }

    @Test
    void getAveragePrice_whenDataExists_returnsAverageRoundedToEightDigits() {
        when(priceRepository.findAveragePrice(SYMBOL, from, to)).thenReturn(new BigDecimal("700.12345678"));

        AveragePriceResponse result = priceService.getAveragePrice(from, to);

        assertEquals(new BigDecimal("700.12345678"), result.averagePrice());
        verify(priceRepository, times(1)).findAveragePrice(SYMBOL, from, to);
    }

    @Test
    void getAveragePrice_whenNoDataInPeriod_throwsPriceNotFoundException() {
        when(priceRepository.findAveragePrice(SYMBOL, from, to)).thenReturn(null);

        assertThrows(PriceNotFoundException.class, () -> priceService.getAveragePrice(from, to));
    }

    @Test
    void getAveragePrice_whenFromAfterTo_throwsInvalidPeriodException() {
        assertThrows(InvalidPeriodException.class, () -> priceService.getAveragePrice(to, from));

        verifyNoInteractions(priceRepository);
    }

    @Test
    void getPrices_whenDataExists_returnsPageWithMappedItems() {
        Price first = price("700.10", Instant.parse("2026-12-10T10:00:00Z"));
        Price second = price("700.20", Instant.parse("2026-12-10T10:00:30Z"));

        Pageable pageable = PageRequest.of(0, 2, Sort.by("fetchedAt"));

        when(priceRepository.findBySymbolAndFetchedAtBetween(SYMBOL, from, to, pageable))
                .thenReturn(new PageImpl<>(List.of(first, second), pageable, 5));

        PageResponse<PriceResponse> result = priceService.getPrices(from, to, 0, 2);

        assertEquals(2, result.items().size());
        assertEquals(new BigDecimal("700.10"), result.items().get(0).price());
        assertEquals(new BigDecimal("700.20"), result.items().get(1).price());
        assertEquals(0, result.page());
        assertEquals(2, result.size());
        assertEquals(5, result.totalElements());
        assertTrue(result.hasNext());
    }

    @Test
    void getPrices_whenFromAfterTo_throwsInvalidPeriodException() {
        assertThrows(InvalidPeriodException.class, () -> priceService.getPrices(to, from, 0, 20));

        verifyNoInteractions(priceRepository);
    }

    @Test
    void getTrend_whenLastPriceHigher_returnsUpward() {
        mockFirstAndLast("600.00", "610.00");

        TrendResponse result = priceService.getTrend(from, to);

        assertEquals(Trend.UPWARD, result.trend());
        assertEquals(SYMBOL, result.symbol());
        assertEquals(from, result.startDate());
        assertEquals(to, result.endDate());
    }

    @Test
    void getTrend_whenLastPriceLower_returnsDownward() {
        mockFirstAndLast("610.00", "600.00");

        assertEquals(Trend.DOWNWARD, priceService.getTrend(from, to).trend());
    }

    @Test
    void getTrend_whenPricesEqual_returnsFlat() {
        mockFirstAndLast("600.00", "600.00");

        assertEquals(Trend.FLAT, priceService.getTrend(from, to).trend());
    }

    @Test
    void getTrend_whenPricesEqualButScaleDiffers_returnsFlat() {
        mockFirstAndLast("600.0", "600.00000000");

        assertEquals(Trend.FLAT, priceService.getTrend(from, to).trend());
    }

    @Test
    void getTrend_whenNoPricesInPeriod_throwsPriceNotFoundException() {
        when(priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(SYMBOL, from, to))
                .thenReturn(Optional.empty());

        assertThrows(PriceNotFoundException.class, () -> priceService.getTrend(from, to));
    }

    @Test
    void getTrend_whenFromAfterTo_throwsInvalidPeriodException() {
        assertThrows(InvalidPeriodException.class, () -> priceService.getTrend(to, from));

        verifyNoInteractions(priceRepository);
    }

    private void mockFirstAndLast(String firstPrice, String lastPrice) {
        when(priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(SYMBOL, from, to))
                .thenReturn(Optional.of(price(firstPrice, from)));
        when(priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(SYMBOL, from, to))
                .thenReturn(Optional.of(price(lastPrice, to)));
    }

    private Price price(String value, Instant fetchedAt) {
        Price price = new Price();
        price.setSymbol(SYMBOL);
        price.setPrice(new BigDecimal(value));
        price.setFetchedAt(fetchedAt);
        return price;
    }
}
