package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Conversation;
import com.ecommerce.ecommercebackend.entity.User;
import com.ecommerce.ecommercebackend.entity.enums.ConversationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    // Toutes les conversations d'un client
    Page<Conversation> findByCustomerOrderByLastMessageAtDesc(User customer, Pageable pageable);

    // Toutes les conversations assignées à un agent (caissier)
    Page<Conversation> findByAgentOrderByLastMessageAtDesc(User agent, Pageable pageable);

    // Conversations non assignées (en attente d'un agent)
    List<Conversation> findByAgentIsNullAndStatusOrderByCreatedAtAsc(ConversationStatus status);

    // Conversations ouvertes pour un agent (dashboard caissier)
    @Query("""
        SELECT c FROM Conversation c
        WHERE (c.agent = :agent OR c.agent IS NULL)
        AND c.status IN ('OPEN','PENDING')
        ORDER BY c.lastMessageAt DESC
    """)
    List<Conversation> findActiveConversationsForAgent(@Param("agent") User agent);

    // Trouver une conversation ouverte existante entre client et agent
    Optional<Conversation> findByCustomerAndStatusIn(User customer, List<ConversationStatus> statuses);

    // Nombre de conversations non lues par agent
    @Query("SELECT COUNT(c) FROM Conversation c WHERE c.agent = :agent AND c.agentUnread > 0")
    long countUnreadByAgent(@Param("agent") User agent);

    // Toutes les convs pour l'admin (toutes statuts)
    @Query("SELECT c FROM Conversation c ORDER BY COALESCE(c.lastMessageAt, c.createdAt) DESC")
    Page<Conversation> findAllForAdmin(Pageable pageable);

    // Conversations pour un caissier : assignées + non assignées (OPEN/PENDING)
    // Permet au caissier de voir et prendre en charge les nouvelles demandes clients
    @Query("""
        SELECT c FROM Conversation c
        WHERE (c.agent = :agent OR c.agent IS NULL)
        AND c.status IN ('OPEN','PENDING')
        ORDER BY COALESCE(c.lastMessageAt, c.createdAt) DESC
    """)
    Page<Conversation> findConversationsForCaissier(@Param("agent") User agent, Pageable pageable);
}