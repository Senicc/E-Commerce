package com.ecommerce.ecommercebackend.controller;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.ecommerce.ecommercebackend.dto.response.ApiResponse;
import com.ecommerce.ecommercebackend.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
@Tag(name = "Fichiers", description = "Upload d'images et de fichiers")
public class FileUploadController {

    private final Cloudinary cloudinary;

    private static final long MAX_SIZE_BYTES  = 10 * 1024 * 1024; // 10 MB
    private static final java.util.Set<String> ALLOWED_TYPES = java.util.Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif",
            "application/pdf", "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    @org.springframework.beans.factory.annotation.Value("${cloudinary.cloud-name:dummy}")
    private String cloudName;

    private static final String UPLOAD_DIR = "uploads/";

    // POST /api/files/upload  — upload image produit (admin/caissier)
    @PostMapping("/upload")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Upload un fichier vers Cloudinary ou localement")
    public ResponseEntity<ApiResponse<UploadResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "ecommerce") String folder) {

        validateFile(file);

        try {
            if (cloudName == null || cloudName.isBlank() || cloudName.equals("dummy")) {
                // Fallback local
                java.io.File dir = new java.io.File(UPLOAD_DIR);
                if (!dir.exists()) dir.mkdirs();

                String originalName = file.getOriginalFilename();
                String extension = originalName != null && originalName.contains(".") 
                        ? originalName.substring(originalName.lastIndexOf(".")) : "";
                String newName = java.util.UUID.randomUUID().toString() + extension;
                java.nio.file.Path filePath = java.nio.file.Paths.get(UPLOAD_DIR, newName);
                
                java.nio.file.Files.copy(file.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                
                // URL servie par WebConfig : /api/uploads/** (avec le préfixe /api du context-path)
                String url = "/api/uploads/" + newName;
                log.info("Fichier uploadé (local) : {} → {}", originalName, url);
                return ResponseEntity.ok(ApiResponse.ok(new UploadResponse(url, newName, originalName)));
            }

            // Cloudinary
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", folder,
                            "resource_type", "auto",
                            "quality", "auto",
                            "fetch_format", "auto"
                    )
            );
            String url      = (String) result.get("secure_url");
            String publicId = (String) result.get("public_id");
            String fileName = file.getOriginalFilename();

            log.info("Fichier uploadé (Cloudinary) : {} → {}", fileName, url);
            return ResponseEntity.ok(ApiResponse.ok(new UploadResponse(url, publicId, fileName)));

        } catch (IOException e) {
            log.error("Erreur upload : ", e);
            throw new BusinessException("Impossible d'uploader le fichier : " + e.getMessage());
        }
    }

    // DELETE /api/files/{publicId}  — supprimer un fichier
    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasAnyRole('ADMIN','CAISSIER')")
    @Operation(summary = "Supprimer un fichier de Cloudinary ou local")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String publicId) {
        try {
            if (cloudName == null || cloudName.isBlank() || cloudName.equals("dummy")) {
                // Mode local
                java.nio.file.Path filePath = java.nio.file.Paths.get(UPLOAD_DIR, publicId);
                java.nio.file.Files.deleteIfExists(filePath);
                return ResponseEntity.ok(ApiResponse.ok("Fichier local supprimé"));
            }
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            return ResponseEntity.ok(ApiResponse.ok("Fichier supprimé"));
        } catch (IOException e) {
            throw new BusinessException("Impossible de supprimer le fichier");
        }
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new BusinessException("Le fichier est vide");
        if (file.getSize() > MAX_SIZE_BYTES)
            throw new BusinessException("Fichier trop volumineux (max 10 MB)");
        if (!ALLOWED_TYPES.contains(file.getContentType()))
            throw new BusinessException("Type de fichier non autorisé : " + file.getContentType());
    }

    public record UploadResponse(String url, String publicId, String fileName) {}
}
