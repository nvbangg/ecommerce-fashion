package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.returnOrder.ReturnOrderRequest;
import com.example.SpringBoot_BE.dto.response.returnOrder.ReturnOrderResponse;
import com.example.SpringBoot_BE.service.ReturnOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/returns")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnOrderService returnService;

    // Helper: get current user ID
    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        Object principal = auth.getPrincipal();
        return (principal instanceof String) ? (String) principal : null;
    }

    // 📃 GET all return orders (ADMIN/EMPLOYEE only, with optional filters)
    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<Page<ReturnOrderResponse>> getAllReturns(Pageable pageable,
                                                                   @RequestParam(required = false) String code,
                                                                   @RequestParam(required = false) String status) {
        return ResponseEntity.ok(returnService.getAll(code, status, pageable));
    }

    // 🔍 Check new returns since timestamp (ADMIN/EMPLOYEE)
    @GetMapping("/has-new")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<Boolean> hasNewReturns(@RequestParam("since") long since) {
        boolean hasNew = returnService.hasNewReturnsAfter(since);
        return ResponseEntity.ok(hasNew);
    }

    // 🔄 UPDATE return order status (ADMIN/EMPLOYEE only)
    @PatchMapping("/{orderCode}/status")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<ReturnOrderResponse> updateReturnStatus(@PathVariable String orderCode,
                                                                  @RequestParam String status) {
        return ResponseEntity.ok(returnService.updateStatus(orderCode, status));
    }

    // 🔄 REQUEST a return (USER only)
    @PostMapping
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ReturnOrderResponse> requestReturn(@RequestBody ReturnOrderRequest req) {
        String userId = getCurrentUserId();
        if (userId == null) {
            throw new RuntimeException("Unauthorized");
        }
        ReturnOrderResponse response = returnService.requestReturn(userId, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 📄 GET my return orders (USER only)
    @GetMapping("/me")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<Page<ReturnOrderResponse>> getMyReturns(Pageable pageable) {
        String userId = getCurrentUserId();
        if (userId == null) {
            throw new RuntimeException("Unauthorized");
        }
        return ResponseEntity.ok(returnService.getByUserId(userId, pageable));
    }
}
