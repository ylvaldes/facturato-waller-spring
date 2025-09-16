package com.ylvaldes.facturatowaller.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.OffsetDateTime;
import java.time.temporal.TemporalAccessor;
import java.util.Optional;

/**
 * Configuración de JPA Auditing para usar OffsetDateTime
 * en lugar del LocalDateTime por defecto
 * 
 * @author YasmaniLedesmaValdez
 */
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "offsetDateTimeProvider")
public class JpaAuditingConfig {

    /**
     * Proveedor de fecha/hora personalizado que usa OffsetDateTime
     * para ser compatible con las entidades que usan OffsetDateTime
     */
    @Bean
    public DateTimeProvider offsetDateTimeProvider() {
        return new DateTimeProvider() {
            @Override
            public Optional<TemporalAccessor> getNow() {
                return Optional.of(OffsetDateTime.now());
            }
        };
    }
}
