package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.model.Payment;
import com.example.SpringBoot_BE.repository.OrderRepository;
import com.example.SpringBoot_BE.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final OrderRepository orderRepo;

    @Transactional
    public Payment createPayment(ObjectId orderId,
                                 Long paymentOrderCode,
                                 String checkoutUrl,
                                 String qrCodeUrl,
                                 Double amountVND) {

        // Kiểm tra trùng lặp (tránh tạo 2 lần nếu retry)
        if (paymentRepo.existsByPaymentOrderCode(paymentOrderCode)) {
            log.warn("Payment đã tồn tại với paymentOrderCode: {}", paymentOrderCode);
            return paymentRepo.findByPaymentOrderCode(paymentOrderCode)
                    .orElseThrow(() -> new RuntimeException("Payment existed but not found"));
        }

        Payment payment = Payment.builder()
                .orderId(orderId)
                .paymentOrderCode(paymentOrderCode)
                .paymentLink(checkoutUrl)
                .qrCodeUrl(qrCodeUrl)
                .amountVND(amountVND)
                .paymentStatus("PENDING")
                .createdAt(LocalDateTime.now())
                .build();

        Payment saved = paymentRepo.save(payment);
        log.info("Tạo Payment thành công → orderCode: {}, paymentOrderCode: {}", orderId, paymentOrderCode);
        return saved;
    }


    @Transactional
    public Payment markAsPaid(Long paymentOrderCode, String transactionId) {
        var optionalPayment = paymentRepo.findByPaymentOrderCode(paymentOrderCode);

        if (optionalPayment.isEmpty()) {
            log.warn("PayOS webhook - Payment not found for paymentOrderCode: {}", paymentOrderCode);
            return null;
        }

        Payment payment = optionalPayment.get();

        if ("PAID".equals(payment.getPaymentStatus())) {
            log.info("PayOS webhook - Payment {} đã được xử lý trước đó (PAID), bỏ qua", paymentOrderCode);
            return payment;
        }

        payment.setPaymentStatus("PAID");
        payment.setTransactionId(transactionId);
        payment.setPaidAt(LocalDateTime.now());
        paymentRepo.save(payment);

        orderRepo.findById(payment.getOrderId())
                .ifPresentOrElse(
                        order -> {
                            order.setStatus("PAID");
                            orderRepo.save(order);
                            log.info("Cập nhật trạng thái đơn hàng {} → PAID", payment.getOrderId());
                        },
                        () -> log.error("Không tìm thấy Order với orderCode: {}", payment.getOrderId())
                );

        log.info("Thanh toán thành công → paymentOrderCode: {}, transactionId: {}", paymentOrderCode, transactionId);
        return payment;
    }


    @Transactional
    public void markAsFailed(Long paymentOrderCode, String reason) {
        paymentRepo.findByPaymentOrderCode(paymentOrderCode)
                .ifPresentOrElse(
                        payment -> {
                            if ("FAILED".equals(payment.getPaymentStatus()) || "CANCELLED".equals(payment.getPaymentStatus())) {
                                log.info("Payment đã được đánh dấu thất bại trước đó → paymentOrderCode: {}", paymentOrderCode);
                                return;
                            }

                            payment.setPaymentStatus("FAILED");
                            payment.setFailureReason(reason);
                            paymentRepo.save(payment);

                            orderRepo.findById(payment.getOrderId())
                                    .ifPresent(order -> {
                                        order.setStatus("CANCELLED");
                                        orderRepo.save(order);
                                        log.info("Đơn hàng {} đã bị hủy do thanh toán thất bại", payment.getOrderId());
                                    });
                        },
                        () -> log.warn("Không tìm thấy Payment để đánh dấu FAILED → paymentOrderCode: {}", paymentOrderCode)
                );
    }
}