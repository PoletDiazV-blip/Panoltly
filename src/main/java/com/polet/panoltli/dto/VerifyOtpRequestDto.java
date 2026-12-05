package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(name = "VerifyOtpRequest", description = "Verificación de cuenta con código OTP")
@Data
public class VerifyOtpRequestDto {
    @Schema(description = "Correo electrónico registrado", example = "ana@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @Email(message = "Debe ser un correo válido")
    @NotBlank(message = "El correo es obligatorio")
    private String email;

    @Schema(description = "Código OTP de 6 dígitos", example = "123456",
            requiredMode = Schema.RequiredMode.REQUIRED, minLength = 6, maxLength = 6)
    @NotBlank(message = "El código OTP es obligatorio")
    @Size(min = 6, max = 6, message = "El OTP debe ser exactamente de 6 dígitos")
    private String otp;
}