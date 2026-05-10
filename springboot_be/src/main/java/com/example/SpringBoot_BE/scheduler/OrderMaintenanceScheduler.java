package com.example.SpringBoot_BE.scheduler;

import com.example.SpringBoot_BE.model.Order;
import com.example.SpringBoot_BE.repository.OrderRepository;
import com.example.SpringBoot_BE.repository.PaymentRepository;
import com.example.SpringBoot_BE.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderMaintenanceScheduler {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    // Chạy mỗi 2 phút
    @Scheduled(fixedRate = 120000) // 2 phút/lần
    @Transactional
    public void cancelExpiredPendingOrders() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(15); // PayOS hết hạn ~10-15p

        List<Order> pendingOrders = orderRepository.findAllByStatusAndPaymentMethodAndCreatedAtBefore(
                "PENDING", "VIETQR", cutoff);

        log.info("Tìm thấy {} đơn PENDING VIETQR quá hạn cần hủy", pendingOrders.size());

        for (Order order : pendingOrders) {
            try {
                // Cập nhật trạng thái
                order.setStatus("CANCELLED");
                orderRepository.save(order);

                // Cập nhật payment nếu có
                paymentRepository.findByOrderId(order.getId()).ifPresent(payment -> {
                    if (!"PAID".equals(payment.getPaymentStatus())) {
                        payment.setPaymentStatus("EXPIRED");
                        paymentRepository.save(payment);
                    }
                });

                log.info("Đã tự động hủy đơn quá hạn: {}", order.getOrderCode());

                // Gửi mail thông báo hủy (tùy chọn)
                sendCancelEmail(order);
            } catch (Exception e) {
                log.error("Lỗi khi hủy đơn {}: {}", order.getOrderCode(), e.getMessage());
            }
        }
    }

    /**
     * Tự động chuyển đơn đã giao sang COMPLETED sau 14 ngày
     * Chạy mỗi ngày lúc 03:00 sáng
     */
    @Scheduled(cron = "0 0 3 * * ?")
    @Transactional
    public void autoCompleteDeliveredOrders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.minusDays(14);

        // lấy các đơn đã giao hơn 14 ngày mà vẫn còn status DELIVERED
        List<Order> orders = orderRepository.findByStatusAndDeliveredAtBefore("DELIVERED", cutoff);

        if (orders.isEmpty()) {
            return;
        }

        log.info("🔁 Tự động COMPLETE {} đơn hàng đã DELIVERED quá 14 ngày", orders.size());

        for (Order order : orders) {
            try {
                order.setStatus("COMPLETED");
                orderRepository.save(order);

                log.info("✅ Auto COMPLETED order {}", order.getOrderCode());

                // Nếu muốn gửi mail cho khách:
                // sendCompletedEmail(order);

            } catch (Exception e) {
                log.error("❌ Lỗi khi auto COMPLETED đơn {}: {}", order.getOrderCode(), e.getMessage());
            }
        }
    }

    private void sendCancelEmail(Order order) {
        // Gửi mail nhẹ nhàng: "Đơn hàng đã hết hạn vì chưa thanh toán"
    }
}
