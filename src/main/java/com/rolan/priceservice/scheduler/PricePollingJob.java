package com.rolan.priceservice.scheduler;

import com.rolan.priceservice.client.AvgPriceResponse;
import com.rolan.priceservice.client.BinanceClient;
import com.rolan.priceservice.config.BinanceProperties;
import com.rolan.priceservice.entity.Price;
import com.rolan.priceservice.repository.PriceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class PricePollingJob {

    private final BinanceClient binanceClient;
    private final PriceRepository priceRepository;
    private final BinanceProperties properties;

    @Scheduled(fixedDelayString = "${binance.poll-interval}")
    public void poll() {
        try {
            AvgPriceResponse response = binanceClient.fetchAveragePrice();

            Price price = new Price();
            price.setSymbol(properties.symbol());
            price.setPrice(response.price());
            price.setFetchedAt(Instant.now());
            priceRepository.save(price);

            log.debug("Saved price {} for {}", price.getPrice(), price.getSymbol());
        } catch (RestClientException exception) {
            log.warn("Failed to fetch price from Binance: {}", exception.getMessage());
        }
    }
}
