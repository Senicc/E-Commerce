package com.ecommerce.ecommercebackend.controller.ws;

import com.ecommerce.ecommercebackend.dto.request.SendMessageRequest;
import com.ecommerce.ecommercebackend.dto.response.MessagingDTOs.*;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.service.MessagingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;

import java.util.UUID;

@Slf4j
@Controller
@RequiredArgsConstructor
public class WebSocketController {

    private final MessagingService messagingService;

    // ----------------------------------------------------------
    // Client envoie un message
    // Destination : /app/chat.send
    // Diffusé vers : /topic/conversation/{id} + /user/{id}/queue/messages
    // ----------------------------------------------------------
    @MessageMapping("/chat.send")
    public void sendMessage(@Payload SendMessageRequest request,
                            @AuthenticationPrincipal User sender) {
        messagingService.sendMessage(sender, request);
    }

    // ----------------------------------------------------------
    // Indicateur de frappe (typing...)
    // Destination : /app/chat.typing
    // Diffusé vers : /topic/conversation/{id}/typing
    // ----------------------------------------------------------
    @MessageMapping("/chat.typing")
    public void typing(@Payload TypingPayload payload,
                       @AuthenticationPrincipal User user) {
        messagingService.broadcastTyping(user, payload.conversationId(), payload.isTyping());
    }

    // ----------------------------------------------------------
    // Marquer les messages comme lus
    // Destination : /app/chat.read
    // ----------------------------------------------------------
    @MessageMapping("/chat.read")
    public void markAsRead(@Payload ReadPayload payload,
                           @AuthenticationPrincipal User user) {
        messagingService.markAsRead(user, payload.conversationId());
    }

    // ----------------------------------------------------------
    // Payloads internes (records simples pour désérialisation)
    // ----------------------------------------------------------
    public record TypingPayload(UUID conversationId, boolean isTyping) {}
    public record ReadPayload(UUID conversationId) {}
}
