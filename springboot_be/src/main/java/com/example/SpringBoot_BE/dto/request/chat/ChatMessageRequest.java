package com.example.SpringBoot_BE.dto.request.chat;

import lombok.Data;

@Data
public class ChatMessageRequest {
    private String conversationId;
    private String content;
}
