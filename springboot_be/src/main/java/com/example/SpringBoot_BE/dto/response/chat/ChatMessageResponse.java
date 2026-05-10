package com.example.SpringBoot_BE.dto.response.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageResponse {
    private String id;
    private String senderType; // USER | EMPLOYEE
    private String senderName;
    private String content;
    private Instant createdAt;
}
