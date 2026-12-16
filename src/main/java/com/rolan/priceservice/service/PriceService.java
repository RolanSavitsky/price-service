package com.rolan.priceservice.service;

import com.rolan.priceservice.config.BinanceProperties;

import com.rolan.priceservice.dto.PriceResponse;
import com.rolan.priceservice.entity.Price;
import com.rolan.priceservice.exception.PriceNotFoundException;
import com.rolan.priceservice.repository.PriceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;


import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class PriceService {


    private final PriceRepository priceRepository;
    private final BinanceProperties properties;

    public PriceResponse getLatest() {
        Price price = priceRepository.findFirstBySymbolOrderByFetchedAtDesc(properties.symbol())
                .orElseThrow(() -> new PriceNotFoundException("No prices saved yet"));

        return new PriceResponse(
                price.getSymbol(),
                price.getPrice(),
                price.getFetchedAt().truncatedTo(ChronoUnit.SECONDS));
    }


}
