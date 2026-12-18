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

    @Autowired
    private PricePollingJob pricePollingJob;

    @Autowired
    private PriceRepository priceRepository;

    @Test
    void poll_whenBinanceResponds_savesPrice() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/api/v3/avgPrice"))
                .willReturn(okJson("""
                        {"mins": 5, "price": "700.10"}
                        """)));

        pricePollingJob.poll();

        assertEquals(1, priceRepository.count());
    }

    @Test
    void poll_whenBinanceFails_savesNothing() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/api/v3/avgPrice"))
                .willReturn(serverError()));

        pricePollingJob.poll();

        assertEquals(0, priceRepository.count());
    }

    @Test
    void poll_whenBinanceTooSlow_savesNothing() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/api/v3/avgPrice"))
                .willReturn(okJson("""
                        {"price": "700.10"}
                        """).withFixedDelay(2000)));

        pricePollingJob.poll();

        assertEquals(0, priceRepository.count());
    }
}
