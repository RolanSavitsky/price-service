package com.rolan.priceservice.controller;

import com.rolan.priceservice.dto.AveragePriceResponse;
import com.rolan.priceservice.dto.PriceResponse;
import com.rolan.priceservice.service.PriceService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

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
}
