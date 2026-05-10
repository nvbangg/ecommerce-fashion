package com.example.SpringBoot_BE.model;

import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "chat_messages")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    @Id
    private ObjectId id;

    private ObjectId conversationId;

    // USER | EMPLOYEE
    private String senderType;

    private ObjectId senderId;
    private String senderName;

    private String content;
    private Instant createdAt;
}
