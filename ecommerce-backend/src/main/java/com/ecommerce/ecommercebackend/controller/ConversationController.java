package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.request.ConversationMessageRequest;
import com.ecommerce.ecommercebackend.dto.request.SendMessageRequest;
import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.dto.response.PageResponse;
import com.ecommerce.ecommercebackend.dto.response.MessagingDTOs.*;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.service.MessagingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/conversations")
@RequiredArgsConstructor
@Tag(name = "Messagerie", description = "Conversations et messages")
public class ConversationController {

    private final MessagingService messagingService;

    // POST /api/conversations  — Client crée une nouvelle conversation
    @PostMapping
    @Operation(summary = "Démarrer une nouvelle conversation")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ConversationDetail>> createConversation(
            @Valid @RequestBody CreateConversationRequest request,
            @AuthenticationPrincipal User currentUser) {
        ConversationDetail result = messagingService.createConversation(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Conversation créée", result));
    }

    // GET /api/conversations  — Liste des conversations de l'utilisateur connecté
    @GetMapping
    @Operation(summary = "Liste de mes conversations")
    public ResponseEntity<ApiResponse<PageResponse<ConversationSummary>>> getMyConversations(
            @AuthenticationPrincipal User currentUser,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<ConversationSummary> page = messagingService.getMyConversations(currentUser, pageable);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.of(page)));
    }

    // GET /api/conversations/{id}/messages  — Historique des messages
    @GetMapping("/{id}/messages")
    @Operation(summary = "Historique des messages d'une conversation")
    public ResponseEntity<ApiResponse<PageResponse<MessageResponse>>> getMessages(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser,
            @PageableDefault(size = 30) Pageable pageable) {
        Page<MessageResponse> page = messagingService.getMessages(currentUser, id, pageable);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.of(page)));
    }

    // POST /api/conversations/{id}/messages — Envoi REST (le frontend n'utilise pas forcément le WebSocket)
    @PostMapping("/{id}/messages")
    @Operation(summary = "Envoyer un message dans une conversation")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MessageResponse>> sendMessage(
            @PathVariable UUID id,
            @Valid @RequestBody ConversationMessageRequest body,
            @AuthenticationPrincipal User currentUser) {
        MessageResponse sent = messagingService.sendMessage(currentUser, new SendMessageRequest(
                id,
                body.content(),
                body.messageType(),
                null,
                null
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Message envoyé", sent));
    }

    // PATCH /api/conversations/{id}/read  — Marquer comme lus (REST fallback)
    @PatchMapping("/{id}/read")
    @Operation(summary = "Marquer tous les messages comme lus")
    public ResponseEntity<ApiResponse<Void>> markAsRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser) {
        messagingService.markAsRead(currentUser, id);
        return ResponseEntity.ok(ApiResponse.ok("Messages marqués comme lus"));
    }

    // PATCH /api/conversations/{id}/assign  — Caissier s'assigne une conversation
    @PatchMapping("/{id}/assign")
    @Operation(summary = "Assigner un agent à la conversation")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    public ResponseEntity<ApiResponse<ConversationDetail>> assignAgent(
            @PathVariable UUID id,
            @RequestParam UUID agentId) {
        ConversationDetail result = messagingService.assignAgent(id, agentId);
        return ResponseEntity.ok(ApiResponse.ok("Agent assigné", result));
    }

    // PATCH /api/conversations/{id}/close  — Fermer une conversation
    @PatchMapping("/{id}/close")
    @Operation(summary = "Fermer une conversation")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    public ResponseEntity<ApiResponse<Void>> closeConversation(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser) {
        messagingService.closeConversation(id, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Conversation fermée"));
    }
}
