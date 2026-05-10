package com.example.SpringBoot_BE.dto.response.chat;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class ChatConversationSummary {
    private String id;
    private String userName;
    private String lastMessageText;
    private Instant lastMessageAt;
    private String status;
}