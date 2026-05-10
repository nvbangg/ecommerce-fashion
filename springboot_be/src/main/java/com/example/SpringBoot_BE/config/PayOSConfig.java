package com.example.SpringBoot_BE.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Data
public class PayOSConfig {

    @Value("${payos.client_id}")
    private String clientId;

    @Value("${payos.api_key}")
    private String apiKey;

    @Value("${payos.checksum_key}")
    private String checksumKey;

    @Value("${payos.return_url}")
    private String returnUrl;

    @Value("${payos.cancel_url}")
    private String cancelUrl;

    @Value("${payos.webhook_url}")
    private String webhookUrl;
}
