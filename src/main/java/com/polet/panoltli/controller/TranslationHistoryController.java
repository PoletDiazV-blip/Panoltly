package com.polet.panoltli.controller;

import com.polet.panoltli.dto.CustomErrorResponse;
import com.polet.panoltli.dto.HistoryPageRequestDto;
import com.polet.panoltli.dto.TranslationHistoryRequestDto;
import com.polet.panoltli.dto.TranslationHistoryResponseDto;
import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.repository.UserRepository;
import com.polet.panoltli.service.TranslationHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Historial", description = "Historial de traducciones del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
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

    @Operation(summary = "Guardar una traducción en el historial")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Entrada creada",
                    content = @Content(schema = @Schema(implementation = TranslationHistoryResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<TranslationHistoryResponseDto> saveTranslation(
            Authentication authentication,
            @Valid @RequestBody TranslationHistoryRequestDto request) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("POST /history - guardando para usuario {}", userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(historyService.saveTranslation(userId, request));
    }

    @Operation(summary = "Consultar mi historial paginado",
            description = "Devuelve el historial del usuario autenticado ordenado por fecha de creación.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de historial del usuario"),
            @ApiResponse(responseCode = "400", description = "Parámetros de paginación inválidos",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @GetMapping("/me")
    public ResponseEntity<Page<TranslationHistoryResponseDto>> getMyHistory(
            Authentication authentication,
            @Valid @ModelAttribute HistoryPageRequestDto pageRequest) {
        UUID userId = resolveCurrentUserId(authentication);
        Pageable pageable = PageRequest.of(
                pageRequest.getPage(),
                pageRequest.getSize(),
                resolveSort(pageRequest.getSort()));
        log.info("GET /history/me - usuario {} page {}", userId, pageable.getPageNumber());
        return ResponseEntity.ok(historyService.getHistoryByUser(userId, pageable));
    }

    @Operation(summary = "Eliminar una entrada del historial")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Entrada eliminada"),
            @ApiResponse(responseCode = "404", description = "La entrada no existe o no pertenece al usuario",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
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

    private Sort resolveSort(String sort) {
        String[] parts = (sort == null || sort.isBlank()) ? new String[]{"createdAt"} : sort.split(",");
        String property = parts[0].isBlank() ? "createdAt" : parts[0].trim();
        Sort.Direction direction = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(direction, property);
    }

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
