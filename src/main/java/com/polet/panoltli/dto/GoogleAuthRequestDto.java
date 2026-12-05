package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(name = "GoogleAuthRequest", description = "Credenciales de Google Sign-In")
public class GoogleAuthRequestDto {

    @NotNull(message = "El idToken de Google es obligatorio")
    @NotBlank(message = "El idToken de Google no puede estar vacío")
    @Schema(description = "ID token emitido por Google Sign-In",
            example = "eyJhbGciOiJSUzI1NiIsImtpZCI6...",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String idToken;

    public String getIdToken() { return idToken; }
    public void setIdToken(String idToken) { this.idToken = idToken; }
}
