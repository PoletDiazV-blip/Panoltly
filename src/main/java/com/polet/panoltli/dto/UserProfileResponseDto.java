package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "UserProfileResponse", description = "Perfil del usuario")
public class UserProfileResponseDto {
    @Schema(description = "Identificador del usuario",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "Nombre completo", example = "Ana López")
    private String name;

    @Schema(description = "Correo electrónico", example = "ana@example.com")
    private String email;

    public UserProfileResponseDto(UUID id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    // Getters
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
}