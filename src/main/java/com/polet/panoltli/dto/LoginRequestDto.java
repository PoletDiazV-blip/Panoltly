package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(name = "LoginRequest", description = "Credenciales de inicio de sesión")
@Data
public class LoginRequestDto {
    @Schema(description = "Correo electrónico registrado", example = "ana@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Email(message = "Debe ser un correo válido")
    @NotBlank(message = "El correo es obligatorio")
    @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
    private String email;

    @Schema(description = "Contraseña de la cuenta", example = "Secreta123",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(max = 72, message = "La contraseña no puede superar los 72 caracteres")
    private String password;
}