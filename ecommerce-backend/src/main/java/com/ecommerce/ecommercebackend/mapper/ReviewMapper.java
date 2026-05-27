package com.ecommerce.ecommercebackend.mapper;

import com.ecommerce.ecommercebackend.dto.response.ReviewResponse;
import com.ecommerce.ecommercebackend.entity.Review;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ReviewMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "authorName", expression = "java(review.getUser() != null ? review.getUser().getFullName() : \"Anonyme\")")
    @Mapping(target = "authorAvatarUrl", source = "user.avatarUrl")
    @Mapping(target = "isVerified", source = "verified")
    @Mapping(target = "isApproved", source = "approved")
    ReviewResponse toResponse(Review review);

    List<ReviewResponse> toResponseList(List<Review> reviews);
}
