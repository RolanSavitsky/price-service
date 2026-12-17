package com.rolan.priceservice.exception;

import java.time.Instant;

public record ErrorResponse(Instant time, int status, String error, String message) {
}
