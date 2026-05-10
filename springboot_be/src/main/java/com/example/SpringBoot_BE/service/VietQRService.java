package com.example.SpringBoot_BE.service;


import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpHeaders;           // ← THIẾU CÁI NÀY
import org.springframework.http.MediaType;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VietQRService {

    private final RestTemplate restTemplate;
    private final String VIETQR_API = "https://api.vietqr.io/v2/generate";

    public String generateQR(String clientId, String accountNo, String accountName,
                             Double amount, String description) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-client-id", clientId);
        headers.set("x-api-key", "your-api-key"); // Lấy từ https://vietqr.io

        Map<String, Object> body = Map.of(
                "accountNo", accountNo,
                "accountName", accountName,
                "amount", amount.intValue(),
                "description", description
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(VIETQR_API, entity, Map.class);

        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        return (String) data.get("qrDataURL"); // URL hình QR
    }
}
