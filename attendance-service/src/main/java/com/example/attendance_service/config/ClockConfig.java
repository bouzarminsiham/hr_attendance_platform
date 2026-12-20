package com.example.attendance_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Les conteneurs Docker sont en UTC : le fuseau de l'entreprise est fixé ici, pas par la machine. */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${attendance.timezone:Africa/Casablanca}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
