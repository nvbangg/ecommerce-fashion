package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.chat.ChatMessageRequest;
import com.example.SpringBoot_BE.dto.response.chat.ChatConversationSummary;
import com.example.SpringBoot_BE.dto.response.chat.ChatMessageResponse;
import com.example.SpringBoot_BE.model.ChatConversation;
import com.example.SpringBoot_BE.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    // ======================================================
    // 🔐 Helper: Lấy userId từ JWT (REST HTTP)
    // ======================================================
    private ObjectId getCurrentUserId() {
        var context = SecurityContextHolder.getContext();
        if (context == null || context.getAuthentication() == null) {
            throw new RuntimeException("❌ No authentication in SecurityContext");
        }
        String principal = (String) context.getAuthentication().getPrincipal();
        try {
            return new ObjectId(principal);
        } catch (Exception e) {
            throw new RuntimeException("❌ Invalid ObjectId in token: " + principal);
        }
    }

    // ======================================================
    // USER bắt đầu chat (REST)
    // ======================================================
    @PostMapping("/start")
    public ChatConversationSummary start() {
        ObjectId userId = getCurrentUserId();
        return chatService.startOrGetConversationForUser(userId);
    }

    // USER lấy conversation hiện tại (REST)
    @GetMapping("/me")
    public ChatConversationSummary getMyConversation() {
        ObjectId userId = getCurrentUserId();
        return chatService.getMyConversation(userId);
    }

    // 📩 Lấy tin nhắn theo phòng chat (REST) – PAGING
    // GET /api/chat/{conversationId}/messages?page=0&size=30
    @GetMapping("/{conversationId}/messages")
    public Page<ChatMessageResponse> getMessages(
            @PathVariable String conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return chatService.getMessagesPaged(conversationId, page, size);
    }

    // 🟣 STAFF: lấy danh sách conversation (REST) – PAGING
    // GET /api/chat/admin/conversations?page=0&size=20
    @GetMapping("/admin/conversations")
    public Page<ChatConversationSummary> getAllForStaff(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return chatService.getAllConversationsForStaffPaged(page, size);
    }

    // ======================================================
    // ⬇ WEBSOCKET gửi tin nhắn
    // ======================================================
    @MessageMapping("/chat/send")
    public void sendMessage(@Payload ChatMessageRequest req, Principal principal) {
        if (!(principal instanceof Authentication auth)) {
            throw new RuntimeException("❌ Unauthenticated WebSocket user");
        }

        String principalStr = (String) auth.getPrincipal();
        ObjectId senderId;
        try {
            senderId = new ObjectId(principalStr);
        } catch (Exception e) {
            throw new RuntimeException("❌ Invalid userId in WebSocket principal: " + principalStr);
        }

        boolean staff = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(r -> r.equals("ADMIN") || r.equals("EMPLOYEE"));

        chatService.receiveFromWebSocket(req, senderId, staff);
    }
}
