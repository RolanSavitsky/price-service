package com.rolan.priceservice.integration;

import com.rolan.priceservice.constant.TestConstants;
import com.rolan.priceservice.dto.Trend;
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
import java.time.temporal.ChronoUnit;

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

    private static final BigDecimal FIRST_PRICE = new BigDecimal("700.1");
    private static final BigDecimal SECOND_PRICE = new BigDecimal("700.2");
    private static final BigDecimal THIRD_PRICE = new BigDecimal("700.3");

    private static final BigDecimal FIRST_AND_PRICE_AVERAGE = new BigDecimal("700.15");

    private final Instant FIRST_TIME = Instant.parse("2026-12-10T10:00:00Z");
    private final Instant SECOND_TIME = Instant.parse("2026-12-10T10:00:30Z");
    private final Instant THIRD_TIME = Instant.parse("2026-12-10T10:01:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PriceRepository priceRepository;

    @Test
    void getLatest_whenPricesExist_returnsNewestPrice() throws Exception {
        savePrice(FIRST_PRICE, FIRST_TIME);
        savePrice(SECOND_PRICE, SECOND_TIME);

        mockMvc.perform(get(LATEST_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value(TestConstants.SYMBOL))
                .andExpect(jsonPath("$.price").value(SECOND_PRICE.toString()))
                .andExpect(jsonPath("$.fetchedAt").value(SECOND_TIME.toString()));
    }

    @Test
    void getLatest_whenNoPrices_returnsNotFound() throws Exception {
        mockMvc.perform(get(LATEST_URL))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAverage_whenPricesInPeriod_returnsAveragePrice() throws Exception {
        savePrice(FIRST_PRICE, FIRST_TIME);
        savePrice(SECOND_PRICE, SECOND_TIME);

        mockMvc.perform(get(AVERAGE_URL + PERIOD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averagePrice").value(FIRST_AND_PRICE_AVERAGE.toString()));
    }

    @Test
    void getAverage_whenPricesOutsidePeriod_ignoresThem() throws Exception {
        savePrice(FIRST_PRICE, FIRST_TIME);
        savePrice(SECOND_PRICE, SECOND_TIME);
        savePrice(THIRD_PRICE, THIRD_TIME.minus(1, ChronoUnit.DAYS));

        mockMvc.perform(get(AVERAGE_URL + PERIOD))
                .andExpect(jsonPath("$.averagePrice").value(FIRST_AND_PRICE_AVERAGE.toString()));
    }

    @Test
    void getAverage_whenNoPricesInPeriod_returnsNotFound() throws Exception {
        mockMvc.perform(get(AVERAGE_URL + PERIOD))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAverage_whenParameterMissing_returnsBadRequest() throws Exception {
        mockMvc.perform(get(AVERAGE_URL + "?from=" + FIRST_TIME.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Required parameter 'to' is missing"));
    }

    @Test
    void getAverage_whenDateInvalid_returnsBadRequest() throws Exception {
        mockMvc.perform(get(AVERAGE_URL + "?from=yesterday&to=" + FIRST_TIME.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPrices_whenPageRequested_returnsRequestedPage() throws Exception {
        savePrice(FIRST_PRICE, FIRST_TIME);
        savePrice(SECOND_PRICE, SECOND_TIME);
        savePrice(THIRD_PRICE, THIRD_TIME);

        mockMvc.perform(get(PRICES_URL + PERIOD + "&page=0&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void getPrices_whenLastPageRequested_hasNoNext() throws Exception {
        savePrice(FIRST_PRICE, FIRST_TIME);
        savePrice(SECOND_PRICE, SECOND_TIME);
        savePrice(THIRD_PRICE, THIRD_TIME);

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
        savePrice(FIRST_PRICE, FIRST_TIME);
        savePrice(SECOND_PRICE, SECOND_TIME);

        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trend").value(Trend.UPWARD.toString()));
    }

    @Test
    void getTrend_whenPriceFalls_returnsDownward() throws Exception {
        savePrice(SECOND_PRICE, FIRST_TIME);
        savePrice(FIRST_PRICE, SECOND_TIME);

        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(jsonPath("$.trend").value(Trend.DOWNWARD.toString()));
    }

    @Test
    void getTrend_whenPriceUnchanged_returnsFlat() throws Exception {
        savePrice(FIRST_PRICE, FIRST_TIME);
        savePrice(FIRST_PRICE, SECOND_TIME);

        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(jsonPath("$.trend").value(Trend.FLAT.toString()));
    }

    @Test
    void getTrend_whenNoPricesInPeriod_returnsNotFound() throws Exception {
        mockMvc.perform(get(TREND_URL + PERIOD))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {PRICES_URL, AVERAGE_URL, TREND_URL})
    void periodEndpoints_whenFromAfterTo_returnsBadRequest(String path) throws Exception {
        mockMvc.perform(get(path + "?from=" + SECOND_TIME + "&to=" + FIRST_TIME))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'from' must not be after 'to'"));
    }

    @Test
    void save_whenSameSymbolAndTime_isRejectedByDatabase() {
        savePrice(FIRST_PRICE, FIRST_TIME);

        assertThrows(DataIntegrityViolationException.class,
                () -> savePrice(FIRST_PRICE, FIRST_TIME));
    }

    private void savePrice(BigDecimal value, Instant fetchedAt) {
        Price price = new Price();
        price.setSymbol(TestConstants.SYMBOL);
        price.setPrice(value);
        price.setFetchedAt(fetchedAt);
        priceRepository.save(price);
    }
}
