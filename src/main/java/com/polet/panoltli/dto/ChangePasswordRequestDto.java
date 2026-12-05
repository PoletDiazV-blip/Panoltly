package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para el cambio de contraseña.
 * Solo acepta los dos campos estrictamente necesarios.
 * Las validaciones se ejecutan automáticamente gracias a @Valid en el controller.
 */
@Schema(name = "ChangePasswordRequest", description = "Cambio de contraseña del usuario autenticado")
public class ChangePasswordRequestDto {

    @Schema(description = "Contraseña actual", example = "Secreta123",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "La contraseña actual es obligatoria")
    private String currentPassword;

    @Schema(description = "Nueva contraseña", example = "NuevaSecreta123",
            requiredMode = Schema.RequiredMode.REQUIRED, minLength = 8, maxLength = 72)
    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La nueva contraseña debe tener entre 8 y 72 caracteres")
    private String newPassword;

    public ChangePasswordRequestDto() {
    }

    public ChangePasswordRequestDto(String currentPassword, String newPassword) {
        this.currentPassword = currentPassword;
        this.newPassword = newPassword;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}