package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(name = "ResetPasswordRequest", description = "Restablecimiento de contraseña con OTP")
@Data
public class ResetPasswordRequestDto {
    @Schema(description = "Correo electrónico registrado", example = "ana@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Email(message = "Debe ser un correo válido")
    @NotBlank(message = "El correo es obligatorio")
    @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
    private String email;

    @Schema(description = "Código OTP de 6 dígitos", example = "123456",
            requiredMode = Schema.RequiredMode.REQUIRED, minLength = 6, maxLength = 6)
    @NotBlank(message = "El código es obligatorio")
    @Size(min = 6, max = 6, message = "El código debe ser exactamente de 6 dígitos")
    private String otp;

    @Schema(description = "Nueva contraseña", example = "NuevaSecreta123",
            requiredMode = Schema.RequiredMode.REQUIRED, minLength = 8, maxLength = 72)
    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La nueva contraseña debe tener entre 8 y 72 caracteres")
    private String newPassword;
}
