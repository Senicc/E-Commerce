package com.ecommerce.ecommercebackend.service;

import com.ecommerce.ecommercebackend.entity.Order;
import com.ecommerce.ecommercebackend.entity.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Slf4j
@Service
public class EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Autowired
    private TemplateEngine templateEngine;

    @Value("${spring.mail.username:noreply@shopmc.mg}")
    private String fromEmail;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    // ----------------------------------------------------------
    // Email de bienvenue après inscription
    // ----------------------------------------------------------

    @Async
    public void sendWelcomeEmail(User user, String verifyToken) {
        Context ctx = new Context();
        ctx.setVariables(Map.of(
                "firstName",   user.getFirstName(),
                "verifyUrl",   frontendUrl + "/auth/verify-email?token=" + verifyToken,
                "frontendUrl", frontendUrl
        ));
        send(user.getEmail(), "Bienvenue sur ShopMG ! 🎉", "email/welcome", ctx);
    }

    // ----------------------------------------------------------
    // Confirmation de commande
    // ----------------------------------------------------------

    @Async
    public void sendOrderConfirmation(Order order) {
        Context ctx = new Context();
        ctx.setVariables(Map.of(
                "firstName",   order.getCustomer().getFirstName(),
                "orderNumber", order.getOrderNumber(),
                "orderUrl",    frontendUrl + "/orders/" + order.getId(),
                "items",       order.getItems(),
                "subtotal",    order.getSubtotal(),
                "shipping",    order.getShippingCost(),
                "discount",    order.getDiscountAmount(),
                "total",       order.getTotalAmount(),
                "address",     order.getShippingAddress()
        ));
        send(
                order.getCustomer().getEmail(),
                "Commande " + order.getOrderNumber() + " confirmée ✓",
                "email/order-confirmation",
                ctx
        );
    }

    // ----------------------------------------------------------
    // Mise à jour statut commande
    // ----------------------------------------------------------

    @Async
    public void sendOrderStatusUpdate(Order order) {
        String subject = switch (order.getStatus()) {
            case SHIPPED   -> "Votre commande " + order.getOrderNumber() + " est expédiée 🚚";
            case DELIVERED -> "Votre commande " + order.getOrderNumber() + " a été livrée ✓";
            case CANCELLED -> "Votre commande " + order.getOrderNumber() + " a été annulée";
            default        -> "Mise à jour de votre commande " + order.getOrderNumber();
        };

        Context ctx = new Context();
        ctx.setVariables(Map.of(
                "firstName",   order.getCustomer().getFirstName(),
                "orderNumber", order.getOrderNumber(),
                "status",      order.getStatus().name(),
                "orderUrl",    frontendUrl + "/orders/" + order.getId()
        ));
        send(order.getCustomer().getEmail(), subject, "email/order-status", ctx);
    }

    // ----------------------------------------------------------
    // Réinitialisation de mot de passe
    // ----------------------------------------------------------

    @Async
    public void sendPasswordReset(User user, String resetToken) {
        Context ctx = new Context();
        ctx.setVariables(Map.of(
                "firstName", user.getFirstName(),
                "resetUrl",  frontendUrl + "/auth/reset-password?token=" + resetToken
        ));
        send(user.getEmail(), "Réinitialisation de votre mot de passe", "email/password-reset", ctx);
    }

    // ----------------------------------------------------------
    // Alerte stock faible (pour les admins)
    // ----------------------------------------------------------

    @Async
    public void sendLowStockAlert(String adminEmail, String productName, int currentStock) {
        Context ctx = new Context();
        ctx.setVariables(Map.of(
                "productName",   productName,
                "currentStock",  currentStock,
                "dashboardUrl",  frontendUrl + "/admin/dashboard"
        ));
        send(adminEmail, "⚠ Stock faible : " + productName, "email/low-stock-alert", ctx);
    }

    // ----------------------------------------------------------
    // Helper privé — envoi générique
    // ----------------------------------------------------------

    private void send(String to, String subject, String template, Context ctx) {
        if (mailSender == null) {
            log.warn("Email non envoyé (JavaMailSender non configuré) : {}", subject);
            return;
        }
        try {
            String html = templateEngine.process(template, ctx);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );
            helper.setFrom(fromEmail, "ShopMG");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Email envoyé à {} : {}", to, subject);
        } catch (MessagingException e) {
            log.error("Erreur envoi email à {} : {}", to, e.getMessage());
        } catch (Exception e) {
            log.error("Erreur inattendue email : {}", e.getMessage());
        }
    }
}