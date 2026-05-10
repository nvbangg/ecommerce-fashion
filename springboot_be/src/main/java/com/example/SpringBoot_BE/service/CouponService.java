package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.request.coupon.CouponRequest;
import com.example.SpringBoot_BE.dto.response.coupon.CouponResponse;
import com.example.SpringBoot_BE.model.Coupon;
import com.example.SpringBoot_BE.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;

    // =====================================================
    // 🧱 Helper: Convert Entity -> DTO
    // =====================================================
    private CouponResponse toResponse(Coupon c) {
        LocalDateTime now = LocalDateTime.now();

        boolean isActive =
                (c.getStartDate() == null || now.isAfter(c.getStartDate())) &&
                        (c.getEndDate() == null || now.isBefore(c.getEndDate())) &&
                        (c.getDeletedAt() == null);

        return CouponResponse.builder()
                .id(c.getId().toHexString())
                .code(c.getCode())
                .discountValue(c.getDiscountValue())
                .startDate(c.getStartDate())
                .endDate(c.getEndDate())
                .usageLimit(c.getUsageLimit())
                .usedCount(c.getUsedCount())
                .isActive(isActive)
                .build();
    }

    // =====================================================
    // ➕ Create
    // =====================================================
    public CouponResponse createCoupon(CouponRequest dto) {
        if (couponRepository.findByCode(dto.getCode()).isPresent()) {
            throw new RuntimeException("Coupon code already exists");
        }

        Coupon c = Coupon.builder()
                .code(dto.getCode().trim().toUpperCase())
                .discountValue(dto.getDiscountValue())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .usageLimit(dto.getUsageLimit() != null ? dto.getUsageLimit() : 1)
                .usedCount(0)
                .createdAt(LocalDateTime.now())
                .build();

        return toResponse(couponRepository.save(c));
    }

    // =====================================================
    // ✏️ Update
    // =====================================================
    public CouponResponse updateCoupon(String idHex, CouponRequest dto) {
        ObjectId id = new ObjectId(idHex);
        Coupon c = couponRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Coupon not found"));

        c.setDiscountValue(dto.getDiscountValue());
        c.setStartDate(dto.getStartDate());
        c.setEndDate(dto.getEndDate());
        c.setUsageLimit(dto.getUsageLimit());
        c.setUpdatedAt(LocalDateTime.now());

        return toResponse(couponRepository.save(c));
    }

    // =====================================================
    // 📃 Get All (có filter keyword, không lấy deleted)
    // =====================================================
    public Page<CouponResponse> getAllCoupons(String keyword, Pageable pageable) {
        Page<Coupon> page;

        if (keyword != null && !keyword.isBlank()) {
            page = couponRepository.findByCodeContainingIgnoreCaseAndDeletedAtIsNullOrderByCreatedAtDesc(keyword, pageable);
        } else {
            page = couponRepository.findByDeletedAtIsNullOrderByCreatedAtDesc(pageable);
        }

        return page.map(this::toResponse);
    }

    // =====================================================
    // 🗑️ Soft Delete
    // =====================================================
    public void softDeleteCoupon(String idHex) {
        ObjectId id = new ObjectId(idHex);
        Coupon c = couponRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Coupon not found"));
        c.setDeletedAt(LocalDateTime.now());
        couponRepository.save(c);
    }
}
