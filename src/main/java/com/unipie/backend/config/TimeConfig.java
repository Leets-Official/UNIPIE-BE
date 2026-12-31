package com.unipie.backend.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    @Bean
    Clock applicationClock() {
        return Clock.system(ApiTemporalPolicy.API_ZONE);
    }
}
