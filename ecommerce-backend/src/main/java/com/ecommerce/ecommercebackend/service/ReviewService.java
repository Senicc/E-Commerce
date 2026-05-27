package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.controller.ReviewController.ReviewRequest;
import com.ecommerce.ecommercebackend.dto.response.ReviewResponse;
import com.ecommerce.ecommercebackend.entity.Order;
import com.ecommerce.ecommercebackend.entity.Product;
import com.ecommerce.ecommercebackend.entity.Review;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.mapper.ReviewMapper;
import com.ecommerce.ecommercebackend.repository.OrderRepository;
import com.ecommerce.ecommercebackend.repository.ProductRepository;
import com.ecommerce.ecommercebackend.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ReviewMapper reviewMapper;

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getProductReviews(UUID productId, Pageable pageable) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
        return reviewRepository.findByProductAndIsApprovedTrueOrderByCreatedAtDesc(product, pageable)
                .map(reviewMapper::toResponse);
    }

    @Transactional
    public ReviewResponse create(ReviewRequest request, User currentUser) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));

        Order order = null;
        if (request.orderId() != null) {
            order = orderRepository.findById(request.orderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable"));
            if (!order.getCustomer().getId().equals(currentUser.getId())) {
                throw new BusinessException("Cette commande ne vous appartient pas");
            }
        }

        if (reviewRepository.existsByProductAndUserAndOrderId(product, currentUser, request.orderId())) {
            throw new BusinessException("Vous avez déjà laissé un avis pour ce produit");
        }

        Review review = Review.builder()
                .product(product)
                .user(currentUser)
                .order(order)
                .rating((short) request.rating())
                .title(request.title())
                .body(request.body())
                .isVerified(order != null)
                .isApproved(false)
                .build();

        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getPending(Pageable pageable) {
        return reviewRepository.findByIsApprovedFalseOrderByCreatedAtAsc(pageable)
                .map(reviewMapper::toResponse);
    }

    @Transactional
    public void approve(UUID id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avis introuvable"));
        review.setApproved(true);
        reviewRepository.save(review);
    }

    @Transactional
    public void delete(UUID id) {
        if (!reviewRepository.existsById(id))
            throw new ResourceNotFoundException("Avis introuvable");
        reviewRepository.deleteById(id);
    }
}
