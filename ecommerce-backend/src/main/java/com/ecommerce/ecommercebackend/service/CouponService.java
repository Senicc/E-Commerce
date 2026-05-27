package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.controller.CouponController.CouponRequest;
import com.ecommerce.ecommercebackend.dto.response.CouponResponse;
import com.ecommerce.ecommercebackend.entity.Coupon;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.mapper.CouponMapper;
import com.ecommerce.ecommercebackend.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final CouponMapper couponMapper;

    @Transactional(readOnly = true)
    public List<CouponResponse> getAll() {
        return couponMapper.toResponseList(couponRepository.findAll());
    }

    @Transactional(readOnly = true)
    public CouponResponse validate(String code) {
        Coupon coupon = couponRepository.findByCodeAndIsActiveTrue(code)
                .orElseThrow(() -> new BusinessException("Code promo invalide ou expiré"));
        if (!coupon.isValid()) {
            throw new BusinessException("Code promo expiré ou limite atteinte");
        }
        return couponMapper.toResponse(coupon);
    }

    @Transactional
    public CouponResponse create(CouponRequest request) {
        if (couponRepository.findByCodeAndIsActiveTrue(request.code().toUpperCase()).isPresent()) {
            throw new BusinessException("Ce code promo existe déjà");
        }
        Coupon coupon = Coupon.builder()
                .code(request.code().toUpperCase())
                .description(request.description())
                .discountType(request.discountType())
                .discountValue(request.discountValue())
                .minOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : BigDecimal.ZERO)
                .maxDiscountAmount(request.maxDiscountAmount())
                .usageLimit(request.usageLimit())
                .isActive(true)
                .startsAt(request.startsAt())
                .expiresAt(request.expiresAt())
                .build();
        return couponMapper.toResponse(couponRepository.save(coupon));
    }

    @Transactional
    public String toggle(UUID id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon introuvable"));
        coupon.setActive(!coupon.isActive());
        couponRepository.save(coupon);
        return coupon.isActive() ? "Coupon activé" : "Coupon désactivé";
    }

    @Transactional
    public void delete(UUID id) {
        if (!couponRepository.existsById(id))
            throw new ResourceNotFoundException("Coupon introuvable");
        couponRepository.deleteById(id);
        log.info("Coupon supprimé : {}", id);
    }
}
