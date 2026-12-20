package com.lifelab.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableAsync
@EnableScheduling
public class AppConfig {

    /** Injected wherever time matters so tests can control it. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
