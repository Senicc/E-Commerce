package com.ecommerce.ecommercebackend.mapper;

import com.ecommerce.ecommercebackend.dto.response.CategoryResponse;
import com.ecommerce.ecommercebackend.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    @Mapping(target = "parentId", source = "parent.id")
    @Mapping(target = "isActive", source = "active")
    CategoryResponse toResponse(Category category);

    @Mapping(target = "parentId", source = "parent.id")
    List<CategoryResponse> toResponseList(List<Category> categories);
}
