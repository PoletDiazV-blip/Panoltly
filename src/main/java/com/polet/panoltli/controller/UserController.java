package com.polet.panoltli.controller;

import com.polet.panoltli.dto.ChangePasswordRequestDto;
import com.polet.panoltli.dto.UserProfileResponseDto;
import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.repository.UserRepository;
import com.polet.panoltli.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
    private final UserRepository userRepository;

    public UserController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    // ====== ENDPOINTS PROPIOS DEL USUARIO AUTENTICADO ======

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponseDto> getMyProfile(Authentication authentication) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("Solicitud GET /users/me recibida para usuario ID: {}", userId);
        return ResponseEntity.ok(userService.getMyProfile(userId));
    }

    @PostMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequestDto request) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("Solicitud POST /users/me/password recibida para usuario ID: {}", userId);
        userService.changePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

    // ====== ENDPOINT PARA ADMINISTRACIÓN (consulta por ID) ======

    @GetMapping("/{id}/profile")
    public ResponseEntity<UserProfileResponseDto> getUserProfile(@PathVariable UUID id) {
        log.info("Solicitud GET recibida en /users/{}/profile", id);
        return ResponseEntity.ok(userService.getUserProfile(id));
    }

    // ====== HELPER ======

    /**
     * El JwtTokenFilter deja el email como "username" en el SecurityContext.
     * Aquí resolvemos ese email a un UUID consultando la BD.
     */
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