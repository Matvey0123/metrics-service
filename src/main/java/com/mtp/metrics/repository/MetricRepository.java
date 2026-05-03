package com.mtp.metrics.repository;

import com.mtp.metrics.model.Metric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface MetricRepository extends JpaRepository<Metric, UUID> {

    @Query("""
            select count(m) as count,
                   avg(m.value) as avg,
                   min(m.value) as min,
                   max(m.value) as max
            from Metric m
            where m.timestamp >= :from and m.timestamp <= :to
            """)
    MetricsStatsProjection aggregateByRange(@Param("from") Instant from, @Param("to") Instant to);
}
