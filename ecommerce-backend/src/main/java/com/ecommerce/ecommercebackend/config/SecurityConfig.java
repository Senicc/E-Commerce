package com.ecommerce.ecommercebackend.config;

import com.ecommerce.ecommercebackend.security.JwtAuthFilter;
import com.ecommerce.ecommercebackend.security.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity           // active @PreAuthorize, @PostAuthorize dans les controllers
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter          jwtAuthFilter;
    private final UserDetailsServiceImpl userDetailsService;

    @Value("${cors.allowed-origins:http://localhost:3000,http://127.0.0.1:3000,http://localhost:5173,http://127.0.0.1:5173}")
    private List<String> allowedOrigins;

    // ----------------------------------------------------------
    // Chaîne de filtres principale
    // ----------------------------------------------------------

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Désactive CSRF (API REST stateless, pas de session)
                .csrf(AbstractHttpConfigurer::disable)

                // CORS
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Gestion des sessions : STATELESS (JWT, pas de session serveur)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // ---- Règles d'accès par URL ----
                .authorizeHttpRequests(auth -> auth

                        // ----- Routes PUBLIQUES (tout le monde, sans token) -----
                        .requestMatchers(
                                "/auth/login",
                                "/auth/register",
                                "/auth/refresh",
                                "/auth/verify-email",
                                "/auth/forgot-password",
                                "/auth/reset-password"
                        ).permitAll()

                        // Catalogue produits : lecture publique
                        .requestMatchers(HttpMethod.GET,
                                "/products/**",
                                "/categories/**",
                                "/reviews/product/**",
                                "/uploads/**"
                        ).permitAll()

                        // Swagger UI
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/api-docs/**",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // WebSocket endpoint
                        .requestMatchers("/ws/**").permitAll()

                        // Actuator health
                        .requestMatchers("/actuator/health").permitAll()

                        // ----- Routes ADMIN uniquement -----
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // ----- Routes ADMIN + CAISSIER -----
                        .requestMatchers(
                                "/orders/all",
                                "/orders/*/status",
                                "/orders/*/assign",
                                "/stock/**",
                                "/reports/**",
                                "/coupons/**"
                        ).hasAnyRole("ADMIN", "CAISSIER")

                        // Gestion produits : ADMIN + CAISSIER
                        .requestMatchers(HttpMethod.POST,   "/products/**").hasAnyRole("ADMIN", "CAISSIER")
                        .requestMatchers(HttpMethod.PUT,    "/products/**").hasAnyRole("ADMIN", "CAISSIER")
                        .requestMatchers(HttpMethod.PATCH,  "/products/**").hasAnyRole("ADMIN", "CAISSIER")
                        .requestMatchers(HttpMethod.DELETE, "/products/**").hasRole("ADMIN")

                        // Gestion catégories : ADMIN seulement
                        .requestMatchers(HttpMethod.POST,   "/categories/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT,    "/categories/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/categories/**").hasRole("ADMIN")

                        // ----- Tout le reste : connecté (CLIENT, CAISSIER ou ADMIN) -----
                        .anyRequest().authenticated()
                )

                // Réponse 401 personnalisée (pas de redirection login HTML)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setContentType("application/json");
                            response.setStatus(401);
                            response.getWriter().write("""
                        {"status":401,"error":"Non authentifié","message":"Token JWT manquant ou invalide"}
                        """);
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setContentType("application/json");
                            response.setStatus(403);
                            response.getWriter().write("""
                        {"status":403,"error":"Accès refusé","message":"Vous n'avez pas les droits nécessaires"}
                        """);
                        })
                )

                // Ajouter le filtre JWT avant le filtre d'auth standard
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // ----------------------------------------------------------
    // CORS
    // ----------------------------------------------------------

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    // ----------------------------------------------------------
    // Beans d'authentification
    // ----------------------------------------------------------

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}