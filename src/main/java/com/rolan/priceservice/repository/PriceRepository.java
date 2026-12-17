package com.rolan.priceservice.repository;

import com.rolan.priceservice.entity.Price;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface PriceRepository extends JpaRepository<Price, Long> {

    Optional<Price> findFirstBySymbolOrderByFetchedAtDesc(String symbol);

    @Query(value = """
            SELECT AVG(price) FROM prices
            WHERE symbol = :symbol AND fetched_at BETWEEN :from AND :to
            """, nativeQuery = true)
    BigDecimal findAveragePrice(@Param("symbol") String symbol,
                                @Param("from") Instant from,
                                @Param("to") Instant to);

    Page<Price> findBySymbolAndFetchedAtBetween(
            String symbol, Instant from, Instant to, Pageable pageable);

    Optional<Price> findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(
            String symbol, Instant from, Instant to);

    Optional<Price> findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(
            String symbol, Instant from, Instant to);
}
