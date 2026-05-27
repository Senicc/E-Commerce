package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.dto.request.SendMessageRequest;
import com.ecommerce.ecommercebackend.dto.response.MessagingDTOs.*;
import com.ecommerce.ecommercebackend.entity.*;
import com.ecommerce.ecommercebackend.entity.enums.ConversationStatus;
import com.ecommerce.ecommercebackend.entity.enums.MessageType;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import com.ecommerce.ecommercebackend.exception.ResourceNotFoundException;
import com.ecommerce.ecommercebackend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessagingService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository      messageRepository;
    private final UserRepository         userRepository;
    private final SimpMessagingTemplate  messagingTemplate;   // envoie via WebSocket

    // ----------------------------------------------------------
    // Créer une nouvelle conversation (client → caissier)
    // ----------------------------------------------------------

    @Transactional
    public ConversationDetail createConversation(User customer,
                                                 CreateConversationRequest request) {
        // Vérifier s'il existe déjà une conversation ouverte
        conversationRepository.findByCustomerAndStatusIn(
                customer, List.of(ConversationStatus.OPEN, ConversationStatus.PENDING)
        ).ifPresent(c -> {
            throw new BusinessException("Vous avez déjà une conversation ouverte (id: " + c.getId() + ")");
        });

        Order linkedOrder = null;
        if (request.orderId() != null) {
            // On pourrait charger la commande ici si besoin
        }

        Conversation conversation = Conversation.builder()
                .customer(customer)
                .status(ConversationStatus.OPEN)
                .subject(request.subject())
                .build();
        conversationRepository.save(conversation);

        // Envoyer le premier message automatiquement
        if (request.firstMessage() != null && !request.firstMessage().isBlank()) {
            sendMessage(customer, new SendMessageRequest(
                    conversation.getId(),
                    request.firstMessage(),
                    MessageType.TEXT,
                    null, null
            ));
        }

        // Notifier les agents disponibles
        notifyAgents(conversation);

        log.info("Nouvelle conversation créée : {} par {}", conversation.getId(), customer.getEmail());
        return toDetail(conversation);
    }

    // ----------------------------------------------------------
    // Envoyer un message
    // ----------------------------------------------------------

    @Transactional
    public MessageResponse sendMessage(User sender, SendMessageRequest request) {
        Conversation conversation = conversationRepository.findById(request.conversationId())
                .orElseThrow(() -> new ResourceNotFoundException("Conversation introuvable"));

        // Vérifier que l'expéditeur fait partie de la conversation
        checkParticipant(sender, conversation);

        // Vérifier que la conversation est encore ouverte
        if (conversation.getStatus() == ConversationStatus.CLOSED) {
            throw new BusinessException("Cette conversation est fermée");
        }

        // Auto-assigner l'agent si la conversation est OPEN et que l'expéditeur est un CAISSIER
        if (conversation.getAgent() == null && sender.getRole().name().equals("CAISSIER")) {
            conversation.setAgent(sender);
            conversation.setStatus(ConversationStatus.PENDING); // passe en cours de traitement
            log.info("Agent {} auto-assigné à la conversation {}", sender.getEmail(), conversation.getId());
        }

        Message message = Message.builder()
                .conversation(conversation)
                .sender(sender)
                .content(request.content())
                .messageType(request.messageType())
                .fileUrl(request.fileUrl())
                .fileName(request.fileName())
                .isRead(false)
                .build();
        messageRepository.save(message);

        // Mettre à jour la conversation
        boolean sentByCustomer = sender.getId().equals(conversation.getCustomer().getId());
        conversation.onNewMessage(sentByCustomer);
        conversationRepository.save(conversation);

        MessageResponse response = toMessageResponse(message);

        // ---- Diffusion WebSocket ----
        // Destinataire principal (client ou agent)
        UUID recipientId = sentByCustomer
                ? (conversation.getAgent() != null ? conversation.getAgent().getId() : null)
                : conversation.getCustomer().getId();

        // Envoi au destinataire via sa queue privée
        if (recipientId != null) {
            messagingTemplate.convertAndSendToUser(
                    recipientId.toString(),
                    "/queue/messages",
                    response
            );
        }

        // Envoi dans le topic de la conversation (pour avoir l'historique en temps réel)
        messagingTemplate.convertAndSend(
                "/topic/conversation/" + conversation.getId(),
                response
        );

        // Notifier le compteur de non-lus
        sendUnreadCountUpdate(conversation);

        log.debug("Message envoyé dans conversation {} par {}", conversation.getId(), sender.getEmail());
        return response;
    }

    // ----------------------------------------------------------
    // Marquer les messages comme lus
    // ----------------------------------------------------------

    @Transactional
    public void markAsRead(User reader, UUID conversationId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation introuvable"));

        checkParticipant(reader, conversation);

        int updated = messageRepository.markAllAsRead(conversation, reader.getId());

        // Remettre le compteur à zéro
        boolean isCustomer = reader.getId().equals(conversation.getCustomer().getId());
        if (isCustomer) {
            conversation.markReadByCustomer();
        } else {
            conversation.markReadByAgent();
        }
        conversationRepository.save(conversation);

        if (updated > 0) {
            // Notifier l'expéditeur que ses messages ont été lus
            messagingTemplate.convertAndSend(
                    "/topic/conversation/" + conversationId + "/read",
                    new ReadReceiptEvent(conversationId, reader.getId(), LocalDateTime.now())
            );
        }
    }

    // ----------------------------------------------------------
    // Diffuser l'indicateur de frappe (typing...)
    // ----------------------------------------------------------

    public void broadcastTyping(User user, UUID conversationId, boolean isTyping) {
        TypingEvent event = new TypingEvent(
                conversationId, user.getId(), user.getFirstName(), isTyping);
        messagingTemplate.convertAndSend(
                "/topic/conversation/" + conversationId + "/typing",
                event
        );
    }

    // ----------------------------------------------------------
    // Assigner un agent à une conversation
    // ----------------------------------------------------------

    @Transactional
    public ConversationDetail assignAgent(UUID conversationId, UUID agentId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation introuvable"));

        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent introuvable"));

        conversation.setAgent(agent);
        conversation.setStatus(ConversationStatus.OPEN);
        conversationRepository.save(conversation);

        // Message système automatique
        Message systemMessage = Message.builder()
                .conversation(conversation)
                .sender(agent)
                .content(agent.getFirstName() + " a rejoint la conversation")
                .messageType(MessageType.SYSTEM)
                .isRead(false)
                .build();
        messageRepository.save(systemMessage);

        messagingTemplate.convertAndSend(
                "/topic/conversation/" + conversationId,
                toMessageResponse(systemMessage)
        );

        log.info("Agent {} assigné à la conversation {}", agent.getEmail(), conversationId);
        return toDetail(conversation);
    }

    // ----------------------------------------------------------
    // Fermer une conversation
    // ----------------------------------------------------------

    @Transactional
    public void closeConversation(UUID conversationId, User closedBy) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation introuvable"));

        conversation.setStatus(ConversationStatus.CLOSED);
        conversation.setClosedAt(LocalDateTime.now());
        conversationRepository.save(conversation);

        Message systemMessage = Message.builder()
                .conversation(conversation)
                .sender(closedBy)
                .content("La conversation a été fermée")
                .messageType(MessageType.SYSTEM)
                .isRead(false)
                .build();
        messageRepository.save(systemMessage);

        messagingTemplate.convertAndSend(
                "/topic/conversation/" + conversationId,
                toMessageResponse(systemMessage)
        );
    }

    // ----------------------------------------------------------
    // Lectures (queries)
    // ----------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<ConversationSummary> getMyConversations(User user, Pageable pageable) {
        String roleName = user.getRole().name();
        Page<Conversation> conversations;

        if ("CLIENT".equals(roleName)) {
            // Le client voit uniquement ses propres conversations
            conversations = conversationRepository.findByCustomerOrderByLastMessageAtDesc(user, pageable);
        } else if ("ADMIN".equals(roleName)) {
            // L'admin voit toutes les conversations (tous statuts)
            conversations = conversationRepository.findAllForAdmin(pageable);
        } else {
            // CAISSIER : voit ses conversations assignées + les non assignées (OPEN/PENDING)
            // Indispensable pour que le caissier puisse prendre en charge les nouvelles demandes
            conversations = conversationRepository.findConversationsForCaissier(user, pageable);
        }

        return conversations.map(c -> toSummary(c, user));
    }

    @Transactional(readOnly = true)
    public Page<MessageResponse> getMessages(User user, UUID conversationId, Pageable pageable) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation introuvable"));
        checkParticipant(user, conversation);
        return messageRepository
                .findByConversationOrderByCreatedAtDesc(conversation, pageable)
                .map(this::toMessageResponse);
    }

    // ----------------------------------------------------------
    // Helpers privés
    // ----------------------------------------------------------

    private void checkParticipant(User user, Conversation conversation) {
        boolean isCustomer = user.getId().equals(conversation.getCustomer().getId());
        boolean isAgent    = conversation.getAgent() != null
                && user.getId().equals(conversation.getAgent().getId());
        boolean isAdmin    = user.getRole().name().equals("ADMIN");
        boolean isCaissierReady = user.getRole().name().equals("CAISSIER") && conversation.getAgent() == null;
        
        if (!isCustomer && !isAgent && !isAdmin && !isCaissierReady) {
            throw new BusinessException("Vous n'êtes pas participant de cette conversation");
        }
    }

    private void notifyAgents(Conversation conversation) {
        // Notifie tous les agents actifs qu'une nouvelle conversation est disponible
        messagingTemplate.convertAndSend(
                "/topic/agents/new-conversation",
                toSummary(conversation, null)
        );
    }

    private void sendUnreadCountUpdate(Conversation conversation) {
        // Mise à jour compteur client
        messagingTemplate.convertAndSendToUser(
                conversation.getCustomer().getId().toString(),
                "/queue/unread-count",
                conversation.getCustomerUnread()
        );
        // Mise à jour compteur agent
        if (conversation.getAgent() != null) {
            messagingTemplate.convertAndSendToUser(
                    conversation.getAgent().getId().toString(),
                    "/queue/unread-count",
                    conversation.getAgentUnread()
            );
        }
    }

    // ----------------------------------------------------------
    // Mappers entité → DTO
    // ----------------------------------------------------------

    private MessageResponse toMessageResponse(Message m) {
        return new MessageResponse(
                m.getId(),
                m.getConversation().getId(),
                new SenderInfo(
                        m.getSender().getId(),
                        m.getSender().getFirstName(),
                        m.getSender().getLastName(),
                        m.getSender().getAvatarUrl(),
                        m.getSender().getRole().name()
                ),
                m.getContent(),
                m.getMessageType(),
                m.getFileUrl(),
                m.getFileName(),
                m.isRead(),
                m.getReadAt(),
                m.getCreatedAt()
        );
    }

    private ConversationSummary toSummary(Conversation c, User viewer) {
        int unread = viewer == null ? 0 :
                viewer.getId().equals(c.getCustomer().getId())
                        ? c.getCustomerUnread()
                        : c.getAgentUnread();

        return new ConversationSummary(
                c.getId(),
                toParticipant(c.getCustomer()),
                c.getAgent() != null ? toParticipant(c.getAgent()) : null,
                c.getStatus(),
                c.getSubject(),
                null, // lastMessage — chargé séparément si nécessaire
                unread,
                c.getLastMessageAt(),
                c.getCreatedAt()
        );
    }

    private ConversationDetail toDetail(Conversation c) {
        return new ConversationDetail(
                c.getId(),
                toParticipant(c.getCustomer()),
                c.getAgent() != null ? toParticipant(c.getAgent()) : null,
                c.getStatus(),
                c.getSubject(),
                c.getOrder() != null ? c.getOrder().getId() : null,
                c.getCreatedAt()
        );
    }

    private ParticipantInfo toParticipant(User u) {
        return new ParticipantInfo(u.getId(), u.getFirstName(), u.getLastName(), u.getAvatarUrl());
    }

    // ---- Événement de lecture reçu ----
    public record ReadReceiptEvent(UUID conversationId, UUID readerId, LocalDateTime readAt) {}
}