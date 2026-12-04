package com.polet.panoltli.controller;

import com.polet.panoltli.dto.TranslationHistoryRequestDto;
import com.polet.panoltli.dto.TranslationHistoryResponseDto;
import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.repository.UserRepository;
import com.polet.panoltli.service.TranslationHistoryService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/history")
public class TranslationHistoryController {

    private static final Logger log = LoggerFactory.getLogger(TranslationHistoryController.class);

    private final TranslationHistoryService historyService;
    private final UserRepository userRepository;

    public TranslationHistoryController(TranslationHistoryService historyService,
                                        UserRepository userRepository) {
        this.historyService = historyService;
        this.userRepository = userRepository;
    }

    // ===== ENDPOINTS DEL USUARIO AUTENTICADO =====

    @PostMapping
    public ResponseEntity<TranslationHistoryResponseDto> saveTranslation(
            Authentication authentication,
            @Valid @RequestBody TranslationHistoryRequestDto request) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("POST /history - guardando para usuario {}", userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(historyService.saveTranslation(userId, request));
    }

    @GetMapping("/me")
    public ResponseEntity<Page<TranslationHistoryResponseDto>> getMyHistory(
            Authentication authentication,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("GET /history/me - usuario {} page {}", userId, pageable.getPageNumber());
        return ResponseEntity.ok(historyService.getHistoryByUser(userId, pageable));
    }

    @DeleteMapping("/{entryId}")
    public ResponseEntity<Void> deleteHistoryEntry(
            Authentication authentication,
            @PathVariable UUID entryId) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("DELETE /history/{} - usuario {}", entryId, userId);
        historyService.deleteHistoryEntry(userId, entryId);
        return ResponseEntity.noContent().build();
    }

    // ===== HELPER =====

    private UUID resolveCurrentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No hay usuario autenticado en el contexto");
        }
        String email = authentication.getName();
        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException(
                        "Usuario autenticado no existe en la base de datos: " + email));
        return user.getId();
    }
}