package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.order.OrderRequest;
import com.example.SpringBoot_BE.dto.response.order.OrderResponse;
import com.example.SpringBoot_BE.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // Helper: Get current user ID from SecurityContext
    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return null;
        }
        Object principal = auth.getPrincipal();
        return (principal instanceof String) ? (String) principal : null;
    }

    // 📃 GET all orders (ADMIN/EMPLOYEE only, with optional filters)
    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<Page<OrderResponse>> getAllOrders(@RequestParam(required = false) String code,
                                                            @RequestParam(required = false) String status,
                                                            Pageable pageable) {
        return ResponseEntity.ok(orderService.getAllOrders(code, status, pageable));
    }

    // 🔍 Check new orders since timestamp (ADMIN/EMPLOYEE)
    @GetMapping("/has-new")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<Boolean> hasNewOrders(@RequestParam("since") long since) {
        boolean hasNew = orderService.hasNewOrdersAfter(since);
        return ResponseEntity.ok(hasNew);
    }

    // 🛒 CREATE new order from cart (USER only)
    @PostMapping
    @PreAuthorize("hasAnyAuthority('GUEST','USER')")
    public ResponseEntity<OrderResponse> createOrder(@RequestBody OrderRequest req) {
        String userId = getCurrentUserId();
        OrderResponse response = orderService.createFromCart(userId, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 📄 GET my orders (USER only)
    @GetMapping("/me")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<Page<OrderResponse>> getMyOrders(Pageable pageable) {
        String userId = getCurrentUserId();
        return ResponseEntity.ok(orderService.getOrdersByUserId(userId, pageable));
    }

    // 🔄 UPDATE order status (ADMIN/EMPLOYEE or the owning USER)
    @PatchMapping("/{orderCode}/status")
    @PreAuthorize("hasAnyAuthority('USER','EMPLOYEE','ADMIN')")
    public ResponseEntity<OrderResponse> updateOrderStatus(@PathVariable String orderCode, @RequestParam String status) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String userId = getCurrentUserId();
        boolean isUser = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("USER"));
        OrderResponse updated;
        if (isUser) {
            updated = orderService.updateStatusByUser(userId, orderCode, status);
        } else {
            // ADMIN or EMPLOYEE
            updated = orderService.updateStatus(orderCode, status);
        }
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/cancel/{orderCode}")
    public ResponseEntity<String> cancelOrder(@PathVariable String orderCode) {
        orderService.cancelPendingOrder(orderCode);
        return ResponseEntity.ok("Order cancelled successfully");
    }
}
