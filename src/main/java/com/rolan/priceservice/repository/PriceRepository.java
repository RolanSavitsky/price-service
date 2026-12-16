package com.rolan.priceservice.repository;

import com.rolan.priceservice.entity.Price;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface PriceRepository extends JpaRepository<Price, Long> {

    Optional<Price> findFirstBySymbolOrderByFetchedAtDesc(String symbol);

    Page<Price> findBySymbolAndFetchedAtBetween(String symbol, Instant from, Instant to, Pageable pageable);
}
