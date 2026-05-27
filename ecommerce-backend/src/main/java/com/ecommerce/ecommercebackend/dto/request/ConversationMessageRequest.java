package com.ecommerce.ecommercebackend.dto.request;

import com.ecommerce.ecommercebackend.entity.enums.MessageType;
import jakarta.validation.constraints.NotBlank;

/**
 * Corps REST pour envoyer un message dans une conversation (sans dupliquer conversationId dans le body).
 */
public record ConversationMessageRequest(
        @NotBlank(message = "Le message ne peut pas être vide")
        String content,

        MessageType messageType
) {
    public ConversationMessageRequest {
        if (messageType == null) {
            messageType = MessageType.TEXT;
        }
    }
}
