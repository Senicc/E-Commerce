package com.ecommerce.ecommercebackend.dto.request;

import com.ecommerce.ecommercebackend.entity.enums.MessageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SendMessageRequest(

        @NotNull(message = "L'ID de conversation est obligatoire")
        UUID conversationId,

        String content,           // null si type = IMAGE ou FILE

        @NotNull
        MessageType messageType,  // TEXT | IMAGE | FILE

        String fileUrl,           // URL Cloudinary si IMAGE ou FILE
        String fileName           // nom original du fichier
) {}