package com.example.SpringBoot_BE.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.payos.PayOS;

@Configuration
@RequiredArgsConstructor
public class PayOSClientConfig {

    private final PayOSConfig config;

    @Bean
    public PayOS payOS() {
        return new PayOS(
                config.getClientId(),
                config.getApiKey(),
                config.getChecksumKey()
        );
    }
}