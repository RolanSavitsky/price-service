package com.rolan.priceservice.controller;

import com.rolan.priceservice.constant.PriceConstants;
import com.rolan.priceservice.dto.AveragePriceResponse;
import com.rolan.priceservice.dto.PageResponse;
import com.rolan.priceservice.dto.PriceResponse;
import com.rolan.priceservice.dto.TrendResponse;
import com.rolan.priceservice.service.PriceService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@Validated
@RestController
@RequestMapping("/api/v1/prices")
@RequiredArgsConstructor
public class PriceController {

    private final PriceService priceService;

    @GetMapping("/latest")
    public ResponseEntity<PriceResponse> getLatest() {
        return ResponseEntity.ok(priceService.getLatest());
    }

    @GetMapping("/average")
    public ResponseEntity<AveragePriceResponse> getAveragePrice(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {

        return ResponseEntity.ok(priceService.getAveragePrice(from, to));
    }

    @GetMapping
    public ResponseEntity<PageResponse<PriceResponse>> getPrices(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(PriceConstants.MAX_PAGE_SIZE) int size) {

        return ResponseEntity.ok(priceService.getPrices(from, to, page, size));
    }

    @GetMapping("/trend")
    public ResponseEntity<TrendResponse> getTrend(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {

        return ResponseEntity.ok(priceService.getTrend(from, to));
    }
}
