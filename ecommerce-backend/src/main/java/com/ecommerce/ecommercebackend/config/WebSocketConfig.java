package com.ecommerce.ecommercebackend.config;

import com.ecommerce.ecommercebackend.security.JwtService;
import com.ecommerce.ecommercebackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.UUID;

@Slf4j
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtService     jwtService;
    private final UserRepository userRepository;

    // ----------------------------------------------------------
    // Endpoint WebSocket + broker de messages
    // ----------------------------------------------------------

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")  // à restreindre en prod
                .withSockJS();                  // fallback pour navigateurs sans WebSocket
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Préfixe des destinations gérées par les @MessageMapping controllers
        registry.setApplicationDestinationPrefixes("/app");

        // Broker in-memory pour diffuser les messages
        // "/topic"  → broadcast (1 → N) ex: notifications globales
        // "/queue"  → point à point (1 → 1) ex: messages privés entre 2 users
        registry.enableSimpleBroker("/topic", "/queue");

        // Préfixe pour les messages privés ciblant un utilisateur spécifique
        registry.setUserDestinationPrefix("/user");
    }

    // ----------------------------------------------------------
    // Intercepteur : valide le JWT à la connexion WebSocket
    // ----------------------------------------------------------

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor =
                        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

                if (accessor == null) return message;

                // Authentification uniquement lors de la connexion STOMP
                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String authHeader = accessor.getFirstNativeHeader("Authorization");

                    if (authHeader != null && authHeader.startsWith("Bearer ")) {
                        String token = authHeader.substring(7);
                        try {
                            String userId = jwtService.extractUserId(token);
                            userRepository.findById(UUID.fromString(userId)).ifPresent(user -> {
                                if (jwtService.isTokenValid(token, user)) {
                                    UsernamePasswordAuthenticationToken auth =
                                            new UsernamePasswordAuthenticationToken(
                                                    user, null, user.getAuthorities());
                                    SecurityContextHolder.getContext().setAuthentication(auth);
                                    accessor.setUser(auth);
                                    log.debug("WebSocket connecté : {}", user.getEmail());
                                }
                            });
                        } catch (Exception e) {
                            log.warn("Token WebSocket invalide : {}", e.getMessage());
                        }
                    }
                }
                return message;
            }
        });
    }
}