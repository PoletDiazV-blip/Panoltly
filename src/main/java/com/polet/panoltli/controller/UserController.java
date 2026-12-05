package com.polet.panoltli.controller;

import com.polet.panoltli.dto.ChangePasswordRequestDto;
import com.polet.panoltli.dto.CustomErrorResponse;
import com.polet.panoltli.dto.UserProfileResponseDto;
import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.repository.UserRepository;
import com.polet.panoltli.service.UserService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Usuarios", description = "Perfil y contraseña del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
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

    @Operation(summary = "Obtener mi perfil")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil del usuario",
                    content = @Content(schema = @Schema(implementation = UserProfileResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponseDto> getMyProfile(Authentication authentication) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("Solicitud GET /users/me recibida para usuario ID: {}", userId);
        return ResponseEntity.ok(userService.getMyProfile(userId));
    }

    @Operation(summary = "Cambiar mi contraseña",
            description = "Verifica la contraseña actual y guarda la nueva.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Contraseña actualizada"),
            @ApiResponse(responseCode = "400", description = "Contraseña actual incorrecta o nueva inválida",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequestDto request) {
        UUID userId = resolveCurrentUserId(authentication);
        log.info("Solicitud POST /users/me/password recibida para usuario {}", userId);
        userService.changePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

    // ====== ENDPOINT PARA ADMINISTRACIÓN (consulta por ID) ======

    @Operation(summary = "Obtener el perfil de un usuario por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil encontrado",
                    content = @Content(schema = @Schema(implementation = UserProfileResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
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
