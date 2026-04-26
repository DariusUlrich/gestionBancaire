package com.ennedibank.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Configuration Jackson ObjectMapper pour la sérialisation/désérialisation JSON
 */
@Configuration
public class JacksonConfig {

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        // Support des types Java 8 (LocalDateTime, LocalDate, etc.)
        mapper.registerModule(new JavaTimeModule());

        // Sérialiser les dates en ISO-8601 (pas en timestamp Unix)
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // Ne pas échouer sur les propriétés JSON inconnues
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        // Ne pas sérialiser les propriétés null
        // mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);

        return mapper;
    }
}
