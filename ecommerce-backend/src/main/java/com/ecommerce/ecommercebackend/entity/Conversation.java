package com.ecommerce.ecommercebackend.entity;

import com.ecommerce.ecommercebackend.entity.enums.ConversationStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "conversations")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Conversation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private User agent;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "conversation_status")
    @Builder.Default
    private ConversationStatus status = ConversationStatus.OPEN;

    @Column(length = 300)
    private String subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @Column(name = "last_message_at")
    private LocalDateTime lastMessageAt;

    @Column(name = "customer_unread", nullable = false)
    @Builder.Default
    private int customerUnread = 0;

    @Column(name = "agent_unread", nullable = false)
    @Builder.Default
    private int agentUnread = 0;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    // ---- Relations ----

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    @Builder.Default
    private List<Message> messages = new ArrayList<>();

    // ---- Helpers ----

    public void markReadByCustomer() {
        this.customerUnread = 0;
    }

    public void markReadByAgent() {
        this.agentUnread = 0;
    }

    public void onNewMessage(boolean sentByCustomer) {
        this.lastMessageAt = LocalDateTime.now();
        if (sentByCustomer) {
            this.agentUnread++;
        } else {
            this.customerUnread++;
        }
    }
}
