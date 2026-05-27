package com.ecommerce.ecommercebackend.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---- 400 : Validation des @Valid ----
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field   = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            errors.put(field, message);
        });
        return ResponseEntity.badRequest().body(
                ErrorResponse.of(400, "Erreur de validation", errors));
    }

    // ---- 400 : Règles métier ----
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException ex) {
        return ResponseEntity.badRequest().body(
                ErrorResponse.of(400, ex.getMessage(), null));
    }

    // ---- 401 : Mauvais identifiants ----
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                ErrorResponse.of(401, "Email ou mot de passe incorrect", null));
    }

    // ---- 403 : Accès refusé ----
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                ErrorResponse.of(403, "Vous n'avez pas les droits nécessaires", null));
    }

    // ---- 404 : Ressource introuvable ----
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ErrorResponse.of(404, ex.getMessage(), null));
    }

    // ---- 400 : JSON invalide ou types incompatibles ----
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        log.warn("Corps JSON invalide ou illisible : {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.badRequest().body(
                ErrorResponse.of(400, "Requête JSON invalide : " + ex.getMostSpecificCause().getMessage(), null));
    }

    // ---- 400 : contrainte SQL (unicité, FK, etc.) ----
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violation d'intégrité : {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.badRequest().body(
                ErrorResponse.of(400, "Données incohérentes avec la base (contrainte)", null));
    }

    // ---- 500 : Erreur inattendue ----
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Erreur inattendue : ", ex);
        return ResponseEntity.internalServerError().body(
                ErrorResponse.of(500, "Une erreur interne s'est produite", null));
    }

    // ---- DTO d'erreur ----
    public record ErrorResponse(
            int                  status,
            String               message,
            Object               details,
            LocalDateTime        timestamp
    ) {
        public static ErrorResponse of(int status, String message, Object details) {
            return new ErrorResponse(status, message, details, LocalDateTime.now());
        }
    }
}