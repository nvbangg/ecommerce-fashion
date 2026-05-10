package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.request.cartItem.CartItemRequest;
import com.example.SpringBoot_BE.dto.request.order.OrderRequest;
import com.example.SpringBoot_BE.dto.response.order.OrderResponse;
import com.example.SpringBoot_BE.dto.response.orderItem.OrderItemResponse;
import com.example.SpringBoot_BE.model.*;
import com.example.SpringBoot_BE.repository.*;
import com.example.SpringBoot_BE.util.CodeGenerator;
import com.example.SpringBoot_BE.util.EmailTemplateBuilder;
import com.example.SpringBoot_BE.util.SendMail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.payos.model.v2.paymentRequests.PaymentLinkItem;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepo;
    private final OrderItemRepository orderItemRepo;
    private final ProductRepository productRepo;
    private final CouponRepository couponRepo;
    private final ProductVariantRepository variantRepo;
    private final CodeGenerator codeGenerator;
    private final SendMail sendMail;
    private final MongoTemplate mongoTemplate;
    private final PayOSService payOSService;
    private final PaymentRepository paymentRepo;        // ĐÃ THÊM
    private final PaymentService paymentService;         // ĐÃ THÊM (nếu bạn tạo PaymentService như mình gợi ý)

    private final SimpMessagingTemplate messaging;

    // =====================================================
    // USER: Tạo đơn từ giỏ hàng
    // =====================================================
    @Transactional
    public OrderResponse createFromCart(String userIdHex, OrderRequest req) {
        // ==================== VALIDATE CART ====================
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        ObjectId userId = null;
        if (userIdHex != null && ObjectId.isValid(userIdHex)) {
            userId = new ObjectId(userIdHex);
        }

        String checkoutSessionId = req.getCheckoutSessionId(); // <-- mới thêm

        // ==================== KIỂM TRA ĐƠN PENDING CỦA PHIÊN NÀY ====================
        if ("VIETQR".equals(req.getPaymentMethod()) && checkoutSessionId != null && !checkoutSessionId.isBlank()) {
            Optional<Order> existingPending = orderRepo.findTopByCheckoutSessionIdAndStatusAndPaymentMethodAndCreatedAtAfter(
                    checkoutSessionId,
                    "PENDING",
                    "VIETQR",
                    LocalDateTime.now().minusMinutes(20) // PayOS link sống ~15–20 phút
            );

            if (existingPending.isPresent()) {
                Order order = existingPending.get();
                log.info("Tái sử dụng đơn cũ cho checkoutSessionId: {} → orderCode: {}", checkoutSessionId, order.getOrderCode());

                List<OrderItem> items = orderItemRepo.findByOrderId(order.getId());
                OrderResponse response = toResponse(order, items);

                // QUAN TRỌNG: Nếu paymentLink vẫn còn hiệu lực → trả về luôn
                if (response.getPaymentLink() != null) {
                    return response; // ← Đây là thứ khiến khách không bị tạo link mới!
                }
            }
        }

        // ==================== TẠO ĐƠN MỚI (nếu chưa có hoặc COD) ====================
        double subtotalUSD = 0.0;
        List<OrderItem> orderItems = new ArrayList<>();
        List<PaymentLinkItem> itemsForPayOS = new ArrayList<>();

        // ------------------- XỬ LÝ SẢN PHẨM & STOCK -------------------
        for (CartItemRequest ci : req.getItems()) {
            if (!ObjectId.isValid(ci.getProductId()) || !ObjectId.isValid(ci.getVariantId())) {
                throw new IllegalArgumentException("Invalid productId or variantId");
            }

            ObjectId productId = new ObjectId(ci.getProductId());
            ObjectId variantId = new ObjectId(ci.getVariantId());

            ProductVariant variant = variantRepo.findById(variantId)
                    .orElseThrow(() -> new RuntimeException("Variant not found"));

            if (variant.getDeletedAt() != null) {
                throw new RuntimeException("Variant is no longer available");
            }
            if (!variant.getProductId().equals(productId)) {
                throw new RuntimeException("Variant does not belong to the specified product");
            }

            int quantity = ci.getQuantity();
            int currentStock = variant.getStock() == null ? 0 : variant.getStock();
            if (currentStock < quantity) {
                throw new RuntimeException("Not enough stock for product variant: " + variantId);
            }

            // Trừ stock
            variant.setStock(currentStock - quantity);
            variantRepo.save(variant);

            double priceUSD = getProductPrice(productId);
            subtotalUSD += quantity * priceUSD;

            orderItems.add(OrderItem.builder()
                    .productId(productId)
                    .variantId(variantId)
                    .quantity(quantity)
                    .price(priceUSD)
                    .build());

            itemsForPayOS.add(PaymentLinkItem.builder()
                    .name("Sản phẩm Trendify")
                    .quantity(quantity)
                    .price(Math.round(priceUSD * 25400))
                    .build());
        }

        // ------------------- COUPON -------------------
        double discountPercent = 0.0;
        double discountValueUSD = 0.0;
        ObjectId couponId = null;

        if (req.getCouponId() != null && !req.getCouponId().isBlank() && ObjectId.isValid(req.getCouponId())) {
            couponId = new ObjectId(req.getCouponId());
            Coupon coupon = couponRepo.findById(couponId)
                    .orElseThrow(() -> new RuntimeException("Invalid coupon"));

            LocalDateTime now = LocalDateTime.now();
            if ((coupon.getStartDate() != null && now.isBefore(coupon.getStartDate()))
                    || (coupon.getEndDate() != null && now.isAfter(coupon.getEndDate()))) {
                throw new RuntimeException("Coupon invalid or expired");
            }

            discountPercent = Optional.ofNullable(coupon.getDiscountValue()).orElse(0.0);
            discountValueUSD = subtotalUSD * discountPercent / 100.0;

            Integer usedCount = coupon.getUsedCount() == null ? 0 : coupon.getUsedCount();
            coupon.setUsedCount(usedCount + 1);
            couponRepo.save(coupon);
        }

        double finalTotalUSD = subtotalUSD - discountValueUSD;
        long amountVND = Math.round(finalTotalUSD * 25400);

        // ------------------- VALIDATE PHƯƠNG THỨC THANH TOÁN -------------------
        String paymentMethod = req.getPaymentMethod();
        if (!"VIETQR".equals(paymentMethod) && !"COD".equals(paymentMethod)) {
            throw new RuntimeException("Phương thức thanh toán không hợp lệ");
        }

        // ------------------- TẠO ORDER -------------------
        String orderCode = generateUniqueDisplayCode();

        Order order = Order.builder()
                .orderCode(orderCode)
                .userId(userId)
                .fullName(req.getFullName())
                .email(req.getEmail())
                .phone(req.getPhone())
                .address(req.getAddress())
                .couponId(couponId)
                .discountPercent(discountPercent)
                .discountValue(discountValueUSD)
                .subtotal(subtotalUSD)
                .finalTotal(finalTotalUSD)
                .status("PENDING")
                .paymentMethod(paymentMethod)
                .checkoutSessionId(checkoutSessionId) // LƯU LẠI ĐỂ CHECK SAU NÀY
                .createdAt(LocalDateTime.now())
                .build();

        orderRepo.save(order);

        // Lưu OrderItem
        for (OrderItem oi : orderItems) {
            oi.setOrderId(order.getId());
            orderItemRepo.save(oi);
        }

        // ==================== COD → HOÀN TẤT LUÔN ====================
        if ("COD".equals(paymentMethod)) {
            String successMessage = """
                <p>Đơn hàng của bạn đã được đặt thành công!</p>
                <p>Mã đơn hàng: <b>%s</b></p>
                <p>Tổng tiền: <b>%,d VNĐ</b></p>
                <p>Chúng tôi sẽ liên hệ xác nhận và giao hàng trong vòng 24h.</p>
                """.formatted(orderCode, amountVND);

            String html = EmailTemplateBuilder.build(
                    customerName(order),
                    "Trendify - Đặt hàng thành công " + orderCode,
                    successMessage,
                    "Xem đơn hàng",
                    "http://localhost:3000/user/profile"
            );

            sendMail.sendMail(order.getEmail(), "Trendify - Đặt hàng thành công " + orderCode, html);
            return toResponse(order, orderItems);
        }

        // ==================== VIETQR → TẠO PAYMENT LINK ====================
        PayOSService.PaymentResult payResult;
        try {
            payResult = payOSService.createPaymentLink(orderCode, amountVND, itemsForPayOS);
        } catch (Exception e) {
            // Hoàn stock nếu tạo link thất bại
            rollbackStock(orderItems);
            throw new RuntimeException("Thanh toán tạm thời không khả dụng. Vui lòng thử lại sau.", e);
        }

        // Tạo bản ghi Payment
        paymentService.createPayment(
                order.getId(),
                payResult.paymentOrderCode(),
                payResult.checkoutUrl(),
                payResult.qrCodeUrl(),
                (double) amountVND
        );

        // Gửi email hướng dẫn thanh toán
        sendPendingPaymentEmail(order, payResult.checkoutUrl(), payResult.qrCodeUrl());

        return toResponse(order, orderItems);
    }

    private String customerName(Order order) {
        return Optional.ofNullable(order.getFullName())
                .filter(s -> !s.isBlank())
                .orElse(order.getEmail().split("@")[0]);
    }

    // Hoàn stock nếu tạo payment link thất bại (tốt nhất nên có)
    private void rollbackStock(List<OrderItem> orderItems) {
        for (OrderItem oi : orderItems) {
            variantRepo.findById(oi.getVariantId()).ifPresent(variant -> {
                variant.setStock(variant.getStock() + oi.getQuantity());
                variantRepo.save(variant);
            });
        }
    }

    private String generateUniqueDisplayCode() {
        String code;
        do {
            code = codeGenerator.generate();
        } while (orderRepo.existsByOrderCode(code));
        return code;
    }

    // =====================================================
    // ADMIN: Cập nhật trạng thái đơn hàng
    // =====================================================
    @Transactional
    public OrderResponse updateStatus(String orderCode, String status) {
        Order order = orderRepo.findByOrderCode(orderCode).orElseThrow(() -> new RuntimeException("Order not found"));

        order.setStatus(status);
        if ("DELIVERED".equalsIgnoreCase(status)) {
            order.setDeliveredAt(LocalDateTime.now());
        }
        orderRepo.save(order);

        sendMail(order.getEmail(), order.getFullName(), orderCode, "Order status updated: <b>" + status + "</b>");

        List<OrderItem> items = orderItemRepo.findByOrderId(order.getId());
        return toResponse(order, items);
    }

    // =====================================================
    // LẤY DANH SÁCH ĐƠN HÀNG (ADMIN)
    // =====================================================
    public Page<OrderResponse> getAllOrders(String code, String status, Pageable pageable) {
        Query query = new Query();
        List<Criteria> filters = new ArrayList<>();

        Criteria paidOrCod = new Criteria().orOperator(Criteria.where("status").ne("PENDING"), Criteria.where("paymentMethod").is("COD"));
        filters.add(paidOrCod);

        if (code != null && !code.isBlank()) {
            filters.add(Criteria.where("orderCode").regex(code, "i"));
        }
        if (status != null && !status.isBlank()) {
            filters.add(Criteria.where("status").is(status));
        }

        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters.toArray(new Criteria[0])));
        }

        Query countQuery = Query.of(query);
        long total = mongoTemplate.count(countQuery, Order.class);

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        query.with(sorted);

        List<Order> orders = mongoTemplate.find(query, Order.class);

        List<OrderResponse> result = orders.stream().map(o -> toResponse(o, orderItemRepo.findByOrderId(o.getId()))).toList();

        return new PageImpl<>(result, sorted, total);
    }

    // =====================================================
    // USER: Lấy đơn hàng của mình
    // =====================================================
    public Page<OrderResponse> getOrdersByUserId(String userIdHex, Pageable pageable) {
        ObjectId userId = new ObjectId(userIdHex);
        Page<Order> page = orderRepo.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return page.map(o -> toResponse(o, orderItemRepo.findByOrderId(o.getId())));
    }

    // =====================================================
    // USER: Cập nhật trạng thái (hoàn thành / trả hàng)
    // =====================================================
    @Transactional
    public OrderResponse updateStatusByUser(String userIdHex, String orderCode, String status) {
        ObjectId userId = new ObjectId(userIdHex);
        Order order = orderRepo.findByOrderCodeAndUserId(orderCode, userId).orElseThrow(() -> new RuntimeException("Order not found or not owned by user"));

        String s = status.trim().toUpperCase();
        Set<String> allowed = Set.of("COMPLETED", "RETURN");
        if (!allowed.contains(s)) {
            throw new RuntimeException("Invalid status: " + s);
        }

        order.setStatus(s);
        orderRepo.save(order);

        sendMail(order.getEmail(), order.getFullName(), orderCode, "Order status updated: <b>" + s + "</b>");

        return toResponse(order, orderItemRepo.findByOrderId(order.getId()));
    }

    // =====================================================
    // Kiểm tra có đơn mới không (dùng cho admin panel)
    // =====================================================
    public boolean hasNewOrdersAfter(long sinceMillis) {
        if (sinceMillis <= 0) return false;
        LocalDateTime since = LocalDateTime.ofInstant(Instant.ofEpochMilli(sinceMillis), ZoneId.systemDefault());
        Query query = new Query(Criteria.where("createdAt").gt(since)).limit(1);
        return mongoTemplate.exists(query, Order.class);
    }

    // =====================================================
    // Helper: Lấy giá sản phẩm
    // =====================================================
    private double getProductPrice(ObjectId productId) {
        Product p = productRepo.findById(productId).orElseThrow(() -> new RuntimeException("Product not found: " + productId));
        return Optional.ofNullable(p.getPrice()).orElse(0.0);
    }

    // =====================================================
    // CHỖ QUAN TRỌNG NHẤT: Mapping Order → OrderResponse + JOIN Payment
    // =====================================================
    private OrderResponse toResponse(Order o, List<OrderItem> items) {
        List<OrderItemResponse> itemDtos = items.stream().map(oi -> OrderItemResponse.builder().id(oi.getId().toHexString()).productId(oi.getProductId().toHexString()).variantId(oi.getVariantId().toHexString()).quantity(oi.getQuantity()).price(oi.getPrice()).build()).toList();

        // Tự động JOIN payment nếu có
        Payment payment = paymentRepo.findByOrderId(o.getId()).orElse(null);

        // Xác định paymentStatus thông minh
        String paymentStatus = "COD".equals(o.getPaymentMethod()) ? "COD" : (payment != null ? payment.getPaymentStatus() : "PENDING");

        return OrderResponse.builder().id(o.getId().toHexString()).orderCode(o.getOrderCode()).userId(o.getUserId() != null ? o.getUserId().toHexString() : null).fullName(o.getFullName()).email(o.getEmail()).phone(o.getPhone()).address(o.getAddress()).couponId(o.getCouponId() != null ? o.getCouponId().toHexString() : null).discountPercent(o.getDiscountPercent()).discountValue(o.getDiscountValue()).subtotal(o.getSubtotal()).finalTotal(o.getFinalTotal()).status(o.getStatus()).deliveredAt(o.getDeliveredAt()).createdAt(o.getCreatedAt()).updatedAt(o.getUpdatedAt()).items(itemDtos).paymentMethod(o.getPaymentMethod()).paymentLink(payment != null ? payment.getPaymentLink() : null).qrCodeUrl(payment != null ? payment.getQrCodeUrl() : null).paymentStatus(paymentStatus).paidAt(payment != null ? payment.getPaidAt() : null).build();
    }

    // =====================================================
    // Gửi mail thông báo
    // =====================================================
    private void sendMail(String email, String fullName, String orderCode, String messageBody) {
        String name = (fullName != null && !fullName.isBlank()) ? fullName : email.split("@")[0];
        String html = EmailTemplateBuilder.build(name, "Order Update - " + orderCode, messageBody, "View Order", "http://localhost:3000/user/profile");
        sendMail.sendMail(email, "Trendify - Order Update " + orderCode, html);
    }

    @Transactional
    public void cancelPendingOrder(String orderCode) {
        Order order = orderRepo.findByOrderCode(orderCode)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException("Only PENDING orders can be cancelled");
        }

        // Hủy đơn
        order.setStatus("CANCELLED");
        orderRepo.save(order);

        // Hoàn lại stock
        List<OrderItem> items = orderItemRepo.findByOrderId(order.getId());
        for (OrderItem item : items) {
            variantRepo.findById(item.getVariantId()).ifPresent(variant -> {
                variant.setStock(variant.getStock() + item.getQuantity());
                variantRepo.save(variant);
            });
        }

        log.info("Đơn hàng {} đã được hủy bởi người dùng", orderCode);
    }





    private void sendPendingPaymentEmail(Order order, String checkoutUrl, String qrCodeUrl) {
        String customerName = Optional.ofNullable(order.getFullName())
                .filter(name -> !name.isBlank())
                .orElse(order.getEmail().split("@")[0]);

        long amountVND = Math.round(order.getFinalTotal() * 25400);

        String htmlContent = EmailTemplateBuilder.build(
                customerName,
                "Vui lòng thanh toán đơn hàng " + order.getOrderCode(),
                """
                <h2>Xin chào <b>%s</b>!</h2>
                
                <p>Cảm ơn bạn đã đặt hàng tại <b>Trendify</b></p>
                
                <p>Đơn hàng của bạn đã được tạo thành công:</p>
                <ul>
                    <li><strong>Mã đơn hàng:</strong> <b style="color:#e74c3c;">%s</b></li>
                    <li><strong>Tổng tiền:</strong> <span style="font-size:1.5em; color:#27ae60; font-weight:bold;">%,d VNĐ</span></li>
                    <li><strong>Phương thức:</strong> Chuyển khoản qua VietQR (PayOS)</li>
                </ul>
                
                <div style="background:#f8f9fa; padding:20px; border-radius:8px; text-align:center; margin:20px 0;">
                    <p style="font-size:1.1em; margin:0 0 15px 0;">
                        Vui lòng thanh toán trong vòng <b>15 phút</b> để chúng tôi xác nhận đơn hàng
                    </p>
                    <a href="%s" style="background:#3498db; color:white; padding:12px 30px; text-decoration:none; border-radius:6px; font-weight:bold; display:inline-block;">
                        Nhấn để thanh toán ngay
                    </a>
                    <p style="margin:15px 0 0 0; color:#7f8c8d;">Hoặc quét mã QR bên dưới bằng app ngân hàng</p>
                </div>
                
                <div style="text-align:center; margin:25px 0;">
                    <img src="%s" alt="QR Code Thanh Toán" style="max-width:250px; height:auto; border:1px solid #ddd; border-radius:8px;" />
                </div>
                
                <p>Nếu bạn không thanh toán trong thời gian trên, đơn hàng sẽ <b>tự động bị hủy</b>.</p>
                <p>Cảm ơn bạn đã tin tưởng Trendify!</p>
                """.formatted(
                        customerName,
                        order.getOrderCode(),
                        amountVND,
                        checkoutUrl,
                        qrCodeUrl
                ),
                "Xem chi tiết đơn hàng",
                "http://localhost:3000/user/profile"
        );

        boolean sent = sendMail.sendMail(
                order.getEmail(),
                "Trendify - Thanh toán đơn hàng " + order.getOrderCode(),
                htmlContent
        );

        if (sent) {
            log.info("Đã gửi email hướng dẫn thanh toán VIETQR cho đơn: {}", order.getOrderCode());
        } else {
            log.warn("Gửi email hướng dẫn thanh toán thất bại cho đơn: {}", order.getOrderCode());
        }
    }
}