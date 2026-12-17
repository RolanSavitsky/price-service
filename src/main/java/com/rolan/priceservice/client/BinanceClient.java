package com.rolan.priceservice.client;

import com.rolan.priceservice.config.BinanceProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BinanceClient {

    private final RestClient restClient;
    private final String symbol;

    public BinanceClient(RestClient.Builder builder, BinanceProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeout());
        factory.setReadTimeout(properties.readTimeout());

        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .build();
        this.symbol = properties.symbol();
    }

    public BinanceAvgPriceResponse fetchAveragePrice() {
        return restClient.get()
                .uri("/api/v3/avgPrice?symbol={symbol}", symbol)
                .retrieve()
                .body(BinanceAvgPriceResponse.class);
    }
}
