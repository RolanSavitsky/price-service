package com.rolan.priceservice.scheduler;

import com.rolan.priceservice.client.BinanceAvgPriceResponse;
import com.rolan.priceservice.client.BinanceClient;
import com.rolan.priceservice.config.BinanceProperties;
import com.rolan.priceservice.constant.TestConstants;
import com.rolan.priceservice.entity.Price;
import com.rolan.priceservice.repository.PriceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PricePollingJobTest {

    @Mock
    private BinanceClient binanceClient;

    @Mock
    private PriceRepository priceRepository;

    @Captor
    private ArgumentCaptor<Price> priceCaptor;

    private PricePollingJob pricePollingJob;

    @BeforeEach
    void setUp() {
        BinanceProperties properties = new BinanceProperties(
                TestConstants.BINANCE_BASE_URL,
                TestConstants.SYMBOL,
                TestConstants.POLL_INTERVAL,
                TestConstants.CONNECT_TIMEOUT,
                TestConstants.READ_TIMEOUT);

        pricePollingJob = new PricePollingJob(binanceClient, priceRepository, properties);
    }

    @Test
    void poll_whenBinanceResponds_savesPriceWithSymbolAndTruncatedTime() {
        BigDecimal price = new BigDecimal("700.05");

        when(binanceClient.fetchAveragePrice())
                .thenReturn(new BinanceAvgPriceResponse(price));

        pricePollingJob.poll();

        verify(priceRepository, times(1)).save(priceCaptor.capture());
        Price saved = priceCaptor.getValue();
        assertEquals(TestConstants.SYMBOL, saved.getSymbol());
        assertEquals(price, saved.getPrice());
        assertEquals(0, saved.getFetchedAt().getNano());
    }

    @Test
    void poll_whenBinanceFails_doesNotThrowAndSavesNothing() {
        when(binanceClient.fetchAveragePrice()).thenThrow(new RestClientException("Binance is down"));

        assertDoesNotThrow(() -> pricePollingJob.poll());

        verifyNoInteractions(priceRepository);
    }
}
