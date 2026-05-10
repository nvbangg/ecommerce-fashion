package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.ChatConversation;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ChatConversationRepository extends MongoRepository<ChatConversation, ObjectId> {

    Optional<ChatConversation> findFirstByUserIdOrderByCreatedAtDesc(ObjectId userId);

    Page<ChatConversation> findAllByOrderByLastMessageAtDesc(Pageable pageable);
}
