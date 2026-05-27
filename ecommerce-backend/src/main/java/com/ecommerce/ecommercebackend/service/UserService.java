package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.controller.UserController.AddressRequest;
import com.ecommerce.ecommercebackend.controller.UserController.ChangePasswordRequest;
import com.ecommerce.ecommercebackend.controller.UserController.UpdateProfileRequest;
import com.ecommerce.ecommercebackend.controller.UserController.UserProfileResponse;
import com.ecommerce.ecommercebackend.dto.response.AddressResponse;
import com.ecommerce.ecommercebackend.entity.Address;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.mapper.AddressMapper;
import com.ecommerce.ecommercebackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AddressMapper addressMapper;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(User currentUser) {
        return toProfile(currentUser);
    }

    @Transactional
    public UserProfileResponse updateProfile(UpdateProfileRequest request, User currentUser) {
        currentUser.setFirstName(request.firstName());
        currentUser.setLastName(request.lastName());
        currentUser.setPhone(request.phone());
        if (request.avatarUrl() != null) currentUser.setAvatarUrl(request.avatarUrl());
        return toProfile(userRepository.save(currentUser));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request, User currentUser) {
        if (!passwordEncoder.matches(request.currentPassword(), currentUser.getPasswordHash())) {
            throw new BusinessException("Mot de passe actuel incorrect");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BusinessException("Les mots de passe ne correspondent pas");
        }
        currentUser.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(currentUser);
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> getAddresses(User currentUser) {
        User user = userRepository.findById(currentUser.getId()).orElseThrow(() -> new ResourceNotFoundException("Utilisateur"));
        return addressMapper.toResponseList(user.getAddresses());
    }

    @Transactional
    public AddressResponse addAddress(AddressRequest request, User currentUser) {
        User user = userRepository.findById(currentUser.getId()).orElseThrow(() -> new ResourceNotFoundException("Utilisateur"));
        
        if (request.isDefault()) {
            user.getAddresses().forEach(a -> a.setDefault(false));
        }

        Address address = Address.builder()
                .user(user)
                .fullName(request.fullName())
                .phone(request.phone())
                .street(request.street())
                .city(request.city())
                .stateProvince(request.stateProvince())
                .postalCode(request.postalCode())
                .country(request.country() != null ? request.country() : "Madagascar")
                .isDefault(request.isDefault())
                .build();

        user.getAddresses().add(address);
        userRepository.save(user);
        return addressMapper.toResponse(address);
    }

    @Transactional
    public AddressResponse updateAddress(UUID addressId, AddressRequest request, User currentUser) {
        User user = userRepository.findById(currentUser.getId()).orElseThrow(() -> new ResourceNotFoundException("Utilisateur"));
        Address address = user.getAddresses().stream()
                .filter(a -> a.getId().equals(addressId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Adresse introuvable"));

        if (request.isDefault()) {
            user.getAddresses().forEach(a -> a.setDefault(false));
        }

        address.setFullName(request.fullName());
        address.setPhone(request.phone());
        address.setStreet(request.street());
        address.setCity(request.city());
        address.setStateProvince(request.stateProvince());
        address.setPostalCode(request.postalCode());
        address.setDefault(request.isDefault());
        userRepository.save(user);

        return addressMapper.toResponse(address);
    }

    @Transactional
    public void deleteAddress(UUID addressId, User currentUser) {
        User user = userRepository.findById(currentUser.getId()).orElseThrow(() -> new ResourceNotFoundException("Utilisateur"));
        boolean removed = user.getAddresses().removeIf(a -> a.getId().equals(addressId));
        if (!removed) throw new ResourceNotFoundException("Adresse introuvable");
        userRepository.save(user);
    }

    private UserProfileResponse toProfile(User u) {
        return new UserProfileResponse(
                u.getId(), u.getFirstName(), u.getLastName(),
                u.getEmail(), u.getPhone(), u.getAvatarUrl(),
                u.getRole().name(), u.isEmailVerified(), u.getCreatedAt()
        );
    }
}
