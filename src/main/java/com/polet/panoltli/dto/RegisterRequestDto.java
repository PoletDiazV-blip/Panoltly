package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(name = "RegisterRequest", description = "Datos para registrar una cuenta nueva")
@Data
public class RegisterRequestDto {

    @Schema(description = "Nombre completo del usuario", example = "Ana López",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 1, max = 100, message = "El nombre debe tener entre 1 y 100 caracteres")
    private String name;

    @Schema(description = "Correo electrónico del usuario", example = "ana@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Email(message = "Debe ser un correo válido")
    @NotBlank(message = "El correo es obligatorio")
    @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
    private String email;

    @Schema(description = "Contraseña (mínimo 6 caracteres)", example = "Secreta123",
            requiredMode = Schema.RequiredMode.REQUIRED, minLength = 6, maxLength = 72)
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, max = 72, message = "La contraseña debe tener entre 6 y 72 caracteres")
    private String password;
}