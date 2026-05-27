package com.ecommerce.ecommercebackend.repository;

import com.ecommerce.ecommercebackend.entity.Conversation;
import com.ecommerce.ecommercebackend.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    // Messages d'une conversation (paginés, du plus récent au plus ancien)
    Page<Message> findByConversationOrderByCreatedAtDesc(Conversation conversation, Pageable pageable);

    // Marquer tous les messages non lus d'une conversation comme lus
    @Modifying
    @Query("""
        UPDATE Message m SET m.isRead = true, m.readAt = CURRENT_TIMESTAMP
        WHERE m.conversation = :conversation
        AND m.sender.id != :readerId
        AND m.isRead = false
    """)
    int markAllAsRead(Conversation conversation, UUID readerId);

    // Nombre de messages non lus dans une conversation pour un utilisateur
    @Query("""
        SELECT COUNT(m) FROM Message m
        WHERE m.conversation = :conversation
        AND m.sender.id != :userId
        AND m.isRead = false
    """)
    long countUnread(Conversation conversation, UUID userId);
}