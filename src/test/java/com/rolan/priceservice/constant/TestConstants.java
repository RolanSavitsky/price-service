package com.rolan.priceservice.constant;

import java.time.Duration;

public final class TestConstants {

    public static final String SYMBOL = "BNBUSDT";
    public static final String BINANCE_BASE_URL = "https://api.binance.com";
    public static final Duration POLL_INTERVAL = Duration.ofSeconds(30);
    public static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    public static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    private TestConstants() {
    }
}
