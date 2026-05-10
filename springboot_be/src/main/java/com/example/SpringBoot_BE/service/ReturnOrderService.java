package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.request.returnItem.ReturnItemRequest;
import com.example.SpringBoot_BE.dto.request.returnOrder.ReturnOrderRequest;
import com.example.SpringBoot_BE.dto.response.returnItem.ReturnItemResponse;
import com.example.SpringBoot_BE.dto.response.returnOrder.ReturnOrderResponse;
import com.example.SpringBoot_BE.model.*;
import com.example.SpringBoot_BE.repository.*;
import com.example.SpringBoot_BE.util.CodeGenerator;
import com.example.SpringBoot_BE.util.EmailTemplateBuilder;
import com.example.SpringBoot_BE.util.SendMail;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReturnOrderService {

    private final ReturnOrderRepository returnRepo;
    private final ReturnItemRepository returnItemRepo;
    private final OrderRepository orderRepo;
    private final OrderItemRepository orderItemRepo;
    private final ProductVariantRepository productVariantRepo;
    private final SendMail sendMail;
    private final MongoTemplate mongoTemplate;
    private final CodeGenerator codeGenerator;

    // WebSocket chỉ dùng cho user gửi return
    private final SimpMessagingTemplate messaging;

    // =====================================================
    // 🟢 USER REQUEST RETURN (Có WebSocket)
    // =====================================================
    @Transactional
    public ReturnOrderResponse requestReturn(String userId, ReturnOrderRequest req) {
        Order order = orderRepo.findByOrderCodeAndUserId(
                req.getOrderCode(),
                new ObjectId(userId)
        ).orElseThrow(() -> new RuntimeException("Order not found or not owned by user"));

        List<OrderItem> orderItems = orderItemRepo.findByOrderId(order.getId());
        List<ReturnItem> createdItems = new ArrayList<>();

        // Generate return code
        String returnCode = codeGenerator.generate().replace("ORD-", "RET-");

        // Create ReturnOrder (❗ XÓA orderCode)
        ReturnOrder ro = ReturnOrder.builder()
                .returnCode(returnCode)
                .orderId(order.getId())
                .userId(new ObjectId(userId))
                .reason(req.getReason())
                .note(req.getNote())
                .status("REQUESTED")
                .refundAmount(0.0)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        returnRepo.save(ro);

        // Create ReturnItems
        if (req.getItems() == null || req.getItems().isEmpty()) {
            for (OrderItem oi : orderItems) {
                createdItems.add(
                        returnItemRepo.save(ReturnItem.builder()
                                .returnOrderId(ro.getId())
                                .orderItemId(oi.getId())
                                .quantity(oi.getQuantity())
                                .unitPrice(oi.getPrice())
                                .status("PENDING")
                                .createdAt(LocalDateTime.now())
                                .build())
                );
            }
        } else {
            for (ReturnItemRequest r : req.getItems()) {
                orderItems.stream()
                        .filter(oi -> oi.getId().equals(new ObjectId(r.getOrderItemId())))
                        .findFirst()
                        .ifPresent(oi -> createdItems.add(
                                returnItemRepo.save(ReturnItem.builder()
                                        .returnOrderId(ro.getId())
                                        .orderItemId(oi.getId())
                                        .quantity(Math.min(r.getQuantity(), oi.getQuantity()))
                                        .unitPrice(Optional.ofNullable(r.getUnitPrice()).orElse(oi.getPrice()))
                                        .status("PENDING")
                                        .createdAt(LocalDateTime.now())
                                        .build())
                        ));
            }
        }

        // Calculate refund
        double refund = createdItems.stream()
                .mapToDouble(i -> i.getQuantity() * i.getUnitPrice())
                .sum();

        ro.setRefundAmount(refund);
        returnRepo.save(ro);

        // update order status
        order.setStatus("RETURN");
        orderRepo.save(order);

        // Send email
        sendMailWithTemplate(
                order.getEmail(),
                order.getFullName(),
                "Trendify Return Requested - " + order.getOrderCode(),
                "🔁 Return requested for order <b>" + order.getOrderCode()
                        + "</b><br>Refund estimate: <b>$" + refund + "</b>",
                "View Return Request",
                "http://localhost:3000/user/profile"
        );

        // WebSocket notify admin
        messaging.convertAndSend("/topic/new-return", (Object) Map.of(
                "code", ro.getReturnCode(),
                "timestamp", System.currentTimeMillis()
        ));

        return toResponse(ro, createdItems);
    }

    // =====================================================
    // 🟣 ADMIN UPDATE STATUS (⚠️ NO WebSocket)
    // =====================================================
    @Transactional
    public ReturnOrderResponse updateStatus(String returnCode, String status) {
        ReturnOrder ro = returnRepo.findByReturnCode(returnCode)
                .orElseThrow(() -> new RuntimeException("Return not found"));

        String s = status.toUpperCase(Locale.ROOT);
        Set<String> allowed = Set.of("APPROVED", "REJECTED", "RECEIVED", "COMPLETED");

        if (!allowed.contains(s))
            throw new RuntimeException("Invalid status: " + s);

        ro.setStatus(s);
        ro.setUpdatedAt(LocalDateTime.now());
        returnRepo.save(ro);

        // COMPLETED => add stock back
        if (s.equals("COMPLETED")) {
            List<ReturnItem> items = returnItemRepo.findByReturnOrderId(ro.getId());
            for (ReturnItem i : items) {
                orderItemRepo.findById(i.getOrderItemId()).ifPresent(oi ->
                        productVariantRepo.findById(oi.getVariantId()).ifPresent(variant -> {
                            variant.setStock(variant.getStock() + i.getQuantity());
                            productVariantRepo.save(variant);
                        })
                );
            }
        }

        // Send mail
        Order order = orderRepo.findById(ro.getOrderId())
                .orElseThrow(() -> new RuntimeException("Original order not found"));

        sendMailWithTemplate(
                order.getEmail(),
                order.getFullName(),
                "Return Order Update - " + ro.getReturnCode(),
                """
                        🔔 Your return request has been <b style='color:#3182CE;'>%s</b>.
                        <br><br>
                        Thank you for your patience — our team will follow up shortly.
                        """.formatted(s),
                "View Return Details",
                "http://localhost:3000/user/profile"
        );

        List<ReturnItem> items = returnItemRepo.findByReturnOrderId(ro.getId());

        // ⚠️ REMOVED: No WebSocket notify on admin update
        // messaging.convertAndSend("/topic/new-return-update", ro.getReturnCode());

        return toResponse(ro, items);
    }

    // =====================================================
    // 📃 ADMIN GET ALL
    // =====================================================
    public Page<ReturnOrderResponse> getAll(String code, String status, Pageable pageable) {
        Query query = new Query();

        List<Criteria> filters = new ArrayList<>();

        if (code != null && !code.isBlank())
            filters.add(Criteria.where("returnCode").regex(code, "i"));

        if (status != null && !status.isBlank())
            filters.add(Criteria.where("status").is(status));

        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters.toArray(new Criteria[0])));
        }

        // ⭐ 1) Clone query để count đúng, không bị skip/limit
        Query countQuery = Query.of(query);

        // ⭐ 2) Count tổng số chính xác
        long total = mongoTemplate.count(countQuery, ReturnOrder.class);

        // ⭐ 3) Apply pageable cho câu query thực
        Pageable sorted = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        query.with(sorted);

        // ⭐ 4) Lấy dữ liệu có paging
        List<ReturnOrder> list = mongoTemplate.find(query, ReturnOrder.class);

        List<ReturnOrderResponse> responses = list.stream()
                .map(ro -> toResponse(ro, returnItemRepo.findByReturnOrderId(ro.getId())))
                .toList();

        // ⭐ 5) Trả về Page
        return new PageImpl<>(responses, sorted, total);
    }

    // =====================================================
    // 👤 USER: GET BY USER
    // =====================================================
    public Page<ReturnOrderResponse> getByUserId(String userId, Pageable pageable) {
        ObjectId uid = new ObjectId(userId);
        Page<ReturnOrder> page = returnRepo.findByUserIdOrderByCreatedAtDesc(uid, pageable);

        return page.map(ro -> {
            List<ReturnItem> items = returnItemRepo.findByReturnOrderId(ro.getId());
            return toResponse(ro, items);
        });
    }

    // =====================================================
    // 🔍 Check new returns after timestamp (millis)
    //   → dùng cho case offline → online
    // =====================================================
    public boolean hasNewReturnsAfter(long sinceMillis) {
        if (sinceMillis <= 0) {
            return false;
        }
        LocalDateTime since = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(sinceMillis),
                ZoneId.systemDefault()
        );
        Query query = new Query();
        query.addCriteria(Criteria.where("createdAt").gt(since));
        query.limit(1);
        return mongoTemplate.exists(query, ReturnOrder.class);
    }

    // =====================================================
    // 🧱 Helper Mapping
    // =====================================================
    private ReturnItemResponse toItemResponse(ReturnItem item) {
        return ReturnItemResponse.builder()
                .id(item.getId().toHexString())
                .orderItemId(item.getOrderItemId().toHexString())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .status(item.getStatus())
                .createdAt(item.getCreatedAt())
                .build();
    }

    private ReturnOrderResponse toResponse(ReturnOrder ro, List<ReturnItem> items) {
        List<ReturnItemResponse> itemResponses = items.stream()
                .map(this::toItemResponse)
                .collect(Collectors.toList());

        String orderCode = orderRepo.findById(ro.getOrderId())
                .map(Order::getOrderCode)
                .orElse(null);

        return ReturnOrderResponse.builder()
                .id(ro.getId().toHexString())
                .returnCode(ro.getReturnCode())
                .orderId(ro.getOrderId().toHexString())
                .orderCode(orderCode)
                .userId(ro.getUserId().toHexString())
                .reason(ro.getReason())
                .note(ro.getNote())
                .status(ro.getStatus())
                .refundAmount(ro.getRefundAmount())
                .items(itemResponses)
                .createdAt(ro.getCreatedAt())
                .updatedAt(ro.getUpdatedAt())
                .build();
    }


    private void sendMailWithTemplate(
            String email,
            String name,
            String title,
            String content,
            String buttonText,
            String buttonLink
    ) {
        String displayName = (name != null && !name.isEmpty())
                ? name
                : email.split("@")[0];

        String html = EmailTemplateBuilder.build(
                displayName,
                title,
                content,
                buttonText,
                buttonLink
        );

        boolean sent = sendMail.sendMail(email, title, html);

        if (!sent) {
            System.err.println("⚠️ Email not sent to " + email);
        }
    }
}
