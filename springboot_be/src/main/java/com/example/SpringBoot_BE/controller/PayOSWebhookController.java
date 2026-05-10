package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.model.Order;
import com.example.SpringBoot_BE.model.Payment;
import com.example.SpringBoot_BE.repository.OrderRepository;
import com.example.SpringBoot_BE.service.CartService;
import com.example.SpringBoot_BE.service.PaymentService;
import com.example.SpringBoot_BE.util.EmailTemplateBuilder;
import com.example.SpringBoot_BE.util.SendMail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.payos.PayOS;
import vn.payos.model.webhooks.Webhook;
import vn.payos.model.webhooks.WebhookData;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/payos/webhook")
@RequiredArgsConstructor
@Slf4j
public class PayOSWebhookController {

    private final PayOS payOS;
    private final PaymentService paymentService;
    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final SendMail sendMail;
    private final SimpMessagingTemplate messaging;

    @PostMapping
    public ResponseEntity<String> handleWebhook(@RequestBody Webhook webhook) {
        try {
            WebhookData data = payOS.webhooks().verify(webhook);

            Long paymentOrderCode = data.getOrderCode();
            String code = data.getCode(); // "00" = thành công
            String desc = data.getDesc();

            log.info("PayOS Webhook → paymentOrderCode: {}, code: {}, desc: {}", paymentOrderCode, code, desc);

            if ("00".equals(code)) {
                String transactionId = data.getReference();

                Payment payment = paymentService.markAsPaid(paymentOrderCode, transactionId);

                if (payment == null) {
                    log.warn("Webhook PayOS: không tìm thấy Payment cho paymentOrderCode {}, bỏ qua.", paymentOrderCode);
                    return ResponseEntity.ok("OK");
                }

                Order order = orderRepository.findById(payment.getOrderId()).orElse(null);
                if (order == null) {
                    log.warn("Không tìm thấy đơn hàng với id: {}", payment.getOrderId());
                    return ResponseEntity.ok("OK");
                }

                // XÓA GIỎ HÀNG
                if (order.getUserId() != null) {
                    try {
                        cartService.clear(order.getUserId().toHexString());
                        log.info("Đã xóa giỏ hàng user {}", order.getUserId().toHexString());
                    } catch (Exception e) {
                        log.error("Lỗi xóa giỏ hàng: {}", e.getMessage());
                    }
                }

                // PUSH REALTIME CHO ADMIN
                messaging.convertAndSend("/topic/new-order", (Object) Map.of(
                        "code", order.getOrderCode(),
                        "total", order.getFinalTotal(),
                        "customer", Optional.ofNullable(order.getFullName()).filter(s -> !s.isBlank()).orElse("Khách lẻ"),
                        "phone", order.getPhone(),
                        "timestamp", System.currentTimeMillis(),
                        "type", "PAID"
                ));

                // GỬI EMAIL XÁC NHẬN
                sendSuccessEmail(order);

                log.info("ĐƠN HÀNG {} ĐÃ THANH TOÁN THÀNH CÔNG!", order.getOrderCode());
            } else {
                paymentService.markAsFailed(paymentOrderCode, desc);
                log.warn("Thanh toán thất bại → paymentOrderCode: {}, lý do: {}", paymentOrderCode, desc);
            }

            return ResponseEntity.ok("OK");

        } catch (Exception e) {
            // ❗ QUAN TRỌNG: KHÔNG TRẢ 400 NỮA
            log.error("Lỗi xử lý webhook PayOS", e);
            // Trả 200 để PayOS không coi webhook là "chết"
            return ResponseEntity.ok("OK");
        }
    }

    private void sendSuccessEmail(Order order) {
        String customerName = Optional.ofNullable(order.getFullName())
                .filter(name -> !name.isBlank())
                .orElse(order.getEmail().split("@")[0]);

        long amountVND = Math.round(order.getFinalTotal() * 25400);

        String htmlContent = EmailTemplateBuilder.build(
                customerName,
                "Thanh toán thành công - Đơn hàng " + order.getOrderCode(),
                """
                        <h2>Xin chào <b>%s</b>!</h2>
                        <p>Chúng tôi đã nhận được thanh toán thành công cho đơn hàng <b style="color:#38A169;">%s</b></p>
                        <p><strong>Số tiền:</strong> <span style="font-size:1.4em; color:#38A169; font-weight:bold;">%,d VNĐ</span></p>
                        <p>Đơn hàng đang được xử lý và sẽ giao trong vòng <b>24-48 giờ</b>.</p>
                        <p>Cảm ơn bạn đã tin tưởng <b>Trendify</b>!</p>
                        """.formatted(customerName, order.getOrderCode(), amountVND),
                "Xem chi tiết đơn hàng",
                "http://localhost:3000/user/profile"
        );

        boolean sent = sendMail.sendMail(
                order.getEmail(),
                "Trendify - Thanh toán thành công đơn hàng " + order.getOrderCode(),
                htmlContent
        );

        if (sent) {
            log.info("Gửi email xác nhận thành công tới: {}", order.getEmail());
        } else {
            log.warn("Gửi email thất bại cho đơn: {}", order.getOrderCode());
        }
    }
}