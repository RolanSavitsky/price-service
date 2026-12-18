package com.rolan.priceservice.integration;

import com.rolan.priceservice.repository.PriceRepository;
import com.rolan.priceservice.scheduler.PricePollingJob;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class PricePollingJobIntegrationTest extends AbstractIntegrationTest {

    private static final String AVG_PRICE_PATH = "/api/v3/avgPrice";
    private static final String AVG_PRICE_BODY = """
            {"mins": 5, "price": "700.10"}
            """;
    private static final int SLOW_RESPONSE_DELAY_MS = 2000;

    @Autowired
    private PricePollingJob pricePollingJob;

    @Autowired
    private PriceRepository priceRepository;

    @Test
    void poll_whenBinanceResponds_savesPrice() {
        WIREMOCK.stubFor(get(urlPathEqualTo(AVG_PRICE_PATH))
                .willReturn(okJson(AVG_PRICE_BODY)));

        pricePollingJob.poll();

        assertEquals(1, priceRepository.count());
    }

    @Test
    void poll_whenBinanceFails_savesNothing() {
        WIREMOCK.stubFor(get(urlPathEqualTo(AVG_PRICE_PATH))
                .willReturn(serverError()));

        pricePollingJob.poll();

        assertEquals(0, priceRepository.count());
    }

    @Test
    void poll_whenBinanceTooSlow_savesNothing() {
        WIREMOCK.stubFor(get(urlPathEqualTo(AVG_PRICE_PATH))
                .willReturn(okJson(AVG_PRICE_BODY).withFixedDelay(SLOW_RESPONSE_DELAY_MS)));

        pricePollingJob.poll();

        assertEquals(0, priceRepository.count());
    }
}
