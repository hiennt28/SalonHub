package com.example.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class PaymentSchemaInitializer {
    private final JdbcTemplate jdbcTemplate;

    @Bean
    public ApplicationRunner ensureRefundedStatusIsAllowed() {
        return args -> {
            jdbcTemplate.execute("ALTER TABLE payment_order DROP CONSTRAINT IF EXISTS payment_order_status_check");
            jdbcTemplate.execute("""
                    ALTER TABLE payment_order
                    ADD CONSTRAINT payment_order_status_check
                    CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'))
                    """);
            log.info("Ensured payment_order_status_check allows REFUNDED status");
        };
    }
}
