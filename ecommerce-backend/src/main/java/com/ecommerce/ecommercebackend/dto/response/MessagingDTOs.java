package com.ecommerce.ecommercebackend.dto.response;

import com.ecommerce.ecommercebackend.entity.enums.ConversationStatus;
import com.ecommerce.ecommercebackend.entity.enums.MessageType;

import java.time.LocalDateTime;
import java.util.UUID;

public class MessagingDTOs {

    // ---- Réponse message individuel ----
    public record MessageResponse(
            UUID            id,
            UUID            conversationId,
            SenderInfo      sender,
            String          content,
            MessageType     messageType,
            String          fileUrl,
            String          fileName,
            boolean         isRead,
            LocalDateTime   readAt,
            LocalDateTime   createdAt
    ) {}

    // ---- Info expéditeur (embarqué dans MessageResponse) ----
    public record SenderInfo(
            UUID    id,
            String  firstName,
            String  lastName,
            String  avatarUrl,
            String  role
    ) {}

    // ---- Résumé conversation (liste) ----
    public record ConversationSummary(
            UUID                id,
            ParticipantInfo     customer,
            ParticipantInfo     agent,       // null si non assignée
            ConversationStatus  status,
            String              subject,
            MessagePreview      lastMessage,
            int                 unreadCount,
            LocalDateTime       lastMessageAt,
            LocalDateTime       createdAt
    ) {}

    // ---- Détail conversation (avec messages) ----
    public record ConversationDetail(
            UUID                id,
            ParticipantInfo     customer,
            ParticipantInfo     agent,
            ConversationStatus  status,
            String              subject,
            UUID                orderId,
            LocalDateTime       createdAt
    ) {}

    // ---- Info participant ----
    public record ParticipantInfo(
            UUID    id,
            String  firstName,
            String  lastName,
            String  avatarUrl
    ) {}

    // ---- Aperçu du dernier message ----
    public record MessagePreview(
            String          content,
            MessageType     type,
            LocalDateTime   sentAt
    ) {}

    // ---- Événement WebSocket : indicateur de frappe ----
    public record TypingEvent(
            UUID    conversationId,
            UUID    userId,
            String  userName,
            boolean isTyping
    ) {}

    // ---- Événement WebSocket : statut de présence ----
    public record PresenceEvent(
            UUID    userId,
            boolean isOnline
    ) {}

    // ---- Demande de création de conversation ----
    public record CreateConversationRequest(
            String subject,
            String firstMessage,
            UUID   orderId       // optionnel — lié à une commande
    ) {}
}