package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.coupon.CouponRequest;
import com.example.SpringBoot_BE.dto.response.coupon.CouponResponse;
import com.example.SpringBoot_BE.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    // 🎟️ GET all coupons (public)
    @GetMapping
    public ResponseEntity<Page<CouponResponse>> getAllCoupons(@RequestParam(required = false) String keyword, Pageable pageable) {
        return ResponseEntity.ok(couponService.getAllCoupons(keyword, pageable));
    }

    // ➕ CREATE new coupon (ADMIN/EMPLOYEE only)
    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<CouponResponse> createCoupon(@RequestBody CouponRequest request) {
        CouponResponse response = couponService.createCoupon(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ♻️ UPDATE coupon (ADMIN/EMPLOYEE only)
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<CouponResponse> updateCoupon(@PathVariable String id, @RequestBody CouponRequest request) {
        return ResponseEntity.ok(couponService.updateCoupon(id, request));
    }

    // 🗑️ DELETE coupon (ADMIN/EMPLOYEE only)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<Void> deleteCoupon(@PathVariable String id) {
        couponService.softDeleteCoupon(id);
        return ResponseEntity.noContent().build();
    }
}
