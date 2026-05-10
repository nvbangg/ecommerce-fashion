package com.example.SpringBoot_BE.model;

import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Document(collection = "chat_conversations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatConversation {

    @Id
    private ObjectId id;

    // User tham gia chat
    private ObjectId userId;
    private String userName;

    // Nhân viên / admin phụ trách (optional)
    private ObjectId assignedEmployeeId;
    private String assignedEmployeeName;

    // OPEN, ASSIGNED, CLOSED
    private String status;

    private String lastMessageText;
    private Instant lastMessageAt;

    private Instant createdAt;
    private Instant updatedAt;

    private String pendingProductType;
    private String collectedGender;
    private String currentRecipient;
    private Integer collectedHeight;
    private Integer collectedWeight;
    private Integer collectedKidHeight;
    private Integer collectedKidWeight;
    private Integer collectedHeightForRecipient;
    private Integer collectedWeightForRecipient;
    private Boolean isForKid;

    private String lastSearchKeyword;
    private List<Map<String, Object>> lastSearchResults;
    private String refinementStyle;
}
