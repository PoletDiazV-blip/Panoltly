package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(name = "LoginResponse", description = "JWT y datos del usuario autenticado")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponseDto {
    @Schema(description = "Token JWT de acceso", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String token;

    @Schema(description = "Nombre del usuario", example = "Ana López")
    private String name;

    @Schema(description = "Correo del usuario", example = "ana@example.com")
    private String email;
}