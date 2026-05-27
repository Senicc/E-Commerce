package com.ecommerce.ecommercebackend.mapper;

import com.ecommerce.ecommercebackend.dto.response.AddressResponse;
import com.ecommerce.ecommercebackend.entity.Address;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AddressMapper {

    @Mapping(target = "isDefault", source = "default")
    AddressResponse toResponse(Address address);

    List<AddressResponse> toResponseList(List<Address> addresses);
}
