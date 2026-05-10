package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.ChatMessage;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ChatMessageRepository extends MongoRepository<ChatMessage, ObjectId> {

    // Paging: page 0 = mới nhất, sort theo createdAt DESC
    Page<ChatMessage> findByConversationIdOrderByCreatedAtDesc(ObjectId conversationId,
                                                               Pageable pageable);
}
