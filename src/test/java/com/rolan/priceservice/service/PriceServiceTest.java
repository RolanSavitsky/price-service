package com.rolan.priceservice.service;

import com.rolan.priceservice.config.BinanceProperties;
import com.rolan.priceservice.constant.TestConstants;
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

    @Mock
    private PriceRepository priceRepository;

    private PriceService priceService;

    private final Instant from = Instant.parse("2026-12-01T00:00:00Z");
    private final Instant to = Instant.parse("2026-12-31T00:00:00Z");

    private static final BigDecimal PRICE = new BigDecimal("700.10");
    private static final BigDecimal HIGHER_PRICE = new BigDecimal("700.20");

    @BeforeEach
    void setUp() {
        BinanceProperties properties = new BinanceProperties(
                TestConstants.BINANCE_BASE_URL,
                TestConstants.SYMBOL,
                TestConstants.POLL_INTERVAL,
                TestConstants.CONNECT_TIMEOUT,
                TestConstants.READ_TIMEOUT);

        priceService = new PriceService(priceRepository, properties);
    }

    @Test
    void getLatest_whenPriceExists_returnResponse() {
        Instant fetchedAt = from;
        Price price = price(PRICE, fetchedAt);

        when(priceRepository.findFirstBySymbolOrderByFetchedAtDesc(TestConstants.SYMBOL)).thenReturn(Optional.of(price));

        PriceResponse result = priceService.getLatest();

        assertEquals(TestConstants.SYMBOL, result.symbol());
        assertEquals(PRICE, result.price());
        assertEquals(fetchedAt, result.fetchedAt());
    }

    @Test
    void getLatest_whenNoPrices_throwsPriceNotFoundException() {
        when(priceRepository.findFirstBySymbolOrderByFetchedAtDesc(TestConstants.SYMBOL)).thenReturn(Optional.empty());

        assertThrows(PriceNotFoundException.class, () -> priceService.getLatest());
    }

    @Test
    void getAveragePrice_whenDataExists_returnsAverageRoundedToEightDigits() {
        BigDecimal price = new BigDecimal("700.12345678");

        when(priceRepository.findAveragePrice(TestConstants.SYMBOL, from, to)).thenReturn(price);

        AveragePriceResponse result = priceService.getAveragePrice(from, to);

        assertEquals(price, result.averagePrice());
        verify(priceRepository, times(1)).findAveragePrice(TestConstants.SYMBOL, from, to);
    }

    @Test
    void getAveragePrice_whenNoDataInPeriod_throwsPriceNotFoundException() {
        when(priceRepository.findAveragePrice(TestConstants.SYMBOL, from, to)).thenReturn(null);

        assertThrows(PriceNotFoundException.class, () -> priceService.getAveragePrice(from, to));
    }

    @Test
    void getAveragePrice_whenFromAfterTo_throwsInvalidPeriodException() {
        assertThrows(InvalidPeriodException.class, () -> priceService.getAveragePrice(to, from));

        verifyNoInteractions(priceRepository);
    }

    @Test
    void getPrices_whenDataExists_returnsPageWithMappedItems() {
        Price first = price(PRICE, from);
        Price second = price(HIGHER_PRICE, to);

        Pageable pageable = PageRequest.of(0, 2, Sort.by("fetchedAt"));

        when(priceRepository.findBySymbolAndFetchedAtBetween(TestConstants.SYMBOL, from, to, pageable))
                .thenReturn(new PageImpl<>(List.of(first, second), pageable, 5));

        PageResponse<PriceResponse> result = priceService.getPrices(from, to, 0, 2);

        assertEquals(2, result.items().size());
        assertEquals(PRICE, result.items().get(0).price());
        assertEquals(HIGHER_PRICE, result.items().get(1).price());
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
        mockFirstAndLast(PRICE, HIGHER_PRICE);

        TrendResponse result = priceService.getTrend(from, to);

        assertEquals(Trend.UPWARD, result.trend());
        assertEquals(TestConstants.SYMBOL, result.symbol());
        assertEquals(from, result.startDate());
        assertEquals(to, result.endDate());
    }

    @Test
    void getTrend_whenLastPriceLower_returnsDownward() {
        mockFirstAndLast(HIGHER_PRICE, PRICE);

        assertEquals(Trend.DOWNWARD, priceService.getTrend(from, to).trend());
    }

    @Test
    void getTrend_whenPricesEqual_returnsFlat() {
        mockFirstAndLast(PRICE, PRICE);

        assertEquals(Trend.FLAT, priceService.getTrend(from, to).trend());
    }

    @Test
    void getTrend_whenPricesEqualButScaleDiffers_returnsFlat() {
        mockFirstAndLast(PRICE, new BigDecimal("700.10000000"));

        assertEquals(Trend.FLAT, priceService.getTrend(from, to).trend());
    }

    @Test
    void getTrend_whenNoPricesInPeriod_throwsPriceNotFoundException() {
        when(priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(TestConstants.SYMBOL, from, to))
                .thenReturn(Optional.empty());

        assertThrows(PriceNotFoundException.class, () -> priceService.getTrend(from, to));
    }

    @Test
    void getTrend_whenFromAfterTo_throwsInvalidPeriodException() {
        assertThrows(InvalidPeriodException.class, () -> priceService.getTrend(to, from));

        verifyNoInteractions(priceRepository);
    }

    private void mockFirstAndLast(BigDecimal firstPrice, BigDecimal lastPrice) {
        when(priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(TestConstants.SYMBOL, from, to))
                .thenReturn(Optional.of(price(firstPrice, from)));
        when(priceRepository.findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(TestConstants.SYMBOL, from, to))
                .thenReturn(Optional.of(price(lastPrice, to)));
    }

    private Price price(BigDecimal value, Instant fetchedAt) {
        Price price = new Price();
        price.setSymbol(TestConstants.SYMBOL);
        price.setPrice(value);
        price.setFetchedAt(fetchedAt);
        return price;
    }
}
