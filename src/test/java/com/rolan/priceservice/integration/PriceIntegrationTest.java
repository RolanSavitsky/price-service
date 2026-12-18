package com.rolan.priceservice.integration;

import com.rolan.priceservice.entity.Price;
import com.rolan.priceservice.repository.PriceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class PriceIntegrationTest extends AbstractIntegrationTest {

    private static final String PRICES_URL = "/api/v1/prices";
    private static final String LATEST_URL = PRICES_URL + "/latest";
    private static final String AVERAGE_URL = PRICES_URL + "/average";
    private static final String TREND_URL = PRICES_URL + "/trend";
    private static final String PERIOD = "?from=2026-12-10T00:00:00Z&to=2026-12-10T23:59:59Z";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PriceRepository priceRepository;

    @Test
    void getLatest_whenPricesExist_returnsNewestPrice() throws Exception {
        savePrice("700.10", "2026-12-10T10:00:00Z");
        savePrice("700.20", "2026-12-10T10:00:30Z");

        mockMvc.perform(get(LATEST_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("BNBUSDT"))
                .andExpect(jsonPath("$.price").value(700.20))
                .andExpect(jsonPath("$.fetchedAt").value("2026-12-10T10:00:30Z"));
    }

    @Test
    void getLatest_whenNoPrices_returnsNotFound() throws Exception {
        mockMvc.perform(get(LATEST_URL))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAverage_whenPricesInPeriod_returnsAveragePrice() throws Exception {
        savePrice("700.10", "2026-12-10T10:00:00Z");
        savePrice("700.20", "2026-12-10T10:00:30Z");

        mockMvc.perform(get(AVERAGE_URL + PERIOD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averagePrice").value("700.15"));
    }

    @Test
    void getAverage_whenPricesOutsidePeriod_ignoresThem() throws Exception {
        savePrice("500.00", "2026-12-09T23:59:59Z");
        savePrice("700.00", "2026-12-10T10:00:00Z");
        savePrice("900.00", "2026-12-11T00:00:00Z");

        mockMvc.perform(get(AVERAGE_URL + PERIOD))
                .andExpect(jsonPath("$.averagePrice").value(700.0));
    }

    @Test
    void getAverage_whenNoPricesInPeriod_returnsNotFound() throws Exception {
        mockMvc.perform(get(AVERAGE_URL + PERIOD))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAverage_whenParameterMissing_returnsBadRequest() throws Exception {
        mockMvc.perform(get(AVERAGE_URL + "?from=2026-12-10T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Required parameter 'to' is missing"));
    }

    @Test
    void getAverage_whenDateInvalid_returnsBadRequest() throws Exception {
        mockMvc.perform(get(AVERAGE_URL + "?from=yesterday&to=2026-12-10T00:00:00Z"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPrices_whenPageRequested_returnsRequestedPage() throws Exception {
        savePrice("700.10", "2026-12-10T10:00:00Z");
        savePrice("700.15", "2026-12-10T10:00:30Z");
        savePrice("700.20", "2026-12-10T10:01:00Z");

        mockMvc.perform(get(PRICES_URL + PERIOD + "&page=0&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void getPrices_whenPricesOnPeriodBounds_includesThem() throws Exception {
        savePrice("700.10", "2026-12-10T00:00:00Z");
        savePrice("700.20", "2026-12-10T23:59:59Z");

        mockMvc.perform(get(PRICES_URL + PERIOD))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void getPrices_whenLastPageRequested_hasNoNext() throws Exception {
        savePrice("700.10", "2026-12-10T10:00:00Z");
        savePrice("700.15", "2026-12-10T10:00:30Z");
        savePrice("700.20", "2026-12-10T10:01:00Z");

        mockMvc.perform(get(PRICES_URL + PERIOD + "&page=1&size=2"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"&page=-1", "&size=0", "&size=101"})
    void getPrices_whenPagingInvalid_returnsBadRequest(String paging) throws Exception {
        mockMvc.perform(get(PRICES_URL + PERIOD + paging))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTrend_whenPriceGrows_returnsUpward() throws Exception {
        savePrice("700.00", "2026-12-10T10:00:00Z");
        savePrice("710.00", "2026-12-10T10:00:30Z");

        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trend").value("UPWARD"));
    }

    @Test
    void getTrend_whenPriceFalls_returnsDownward() throws Exception {
        savePrice("710.00", "2026-12-10T10:00:00Z");
        savePrice("700.00", "2026-12-10T10:00:30Z");

        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(jsonPath("$.trend").value("DOWNWARD"));
    }

    @Test
    void getTrend_whenPriceUnchanged_returnsFlat() throws Exception {
        savePrice("700.00", "2026-12-10T10:00:00Z");
        savePrice("700.00", "2026-12-10T10:00:30Z");

        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(jsonPath("$.trend").value("FLAT"));
    }

    @Test
    void getTrend_whenNoPricesInPeriod_returnsNotFound() throws Exception {
        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {PRICES_URL, AVERAGE_URL, TREND_URL})
    void periodEndpoints_whenFromAfterTo_returnsBadRequest(String path) throws Exception {
        mockMvc.perform(get(path + "?from=2026-12-11T00:00:00Z&to=2026-12-10T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'from' must not be after 'to'"));
    }

    @Test
    void save_whenSameSymbolAndTime_isRejectedByDatabase() {
        savePrice("700.10", "2026-12-10T10:00:00Z");

        assertThrows(DataIntegrityViolationException.class,
                () -> savePrice("700.20", "2026-12-10T10:00:00Z"));
    }

    private void savePrice(String value, String fetchedAt) {
        Price price = new Price();
        price.setSymbol("BNBUSDT");
        price.setPrice(new BigDecimal(value));
        price.setFetchedAt(Instant.parse(fetchedAt));
        priceRepository.save(price);
    }
}
