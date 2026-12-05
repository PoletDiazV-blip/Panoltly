package com.polet.panoltli.controller;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.polet.panoltli.dto.CustomErrorResponse;
import com.polet.panoltli.dto.ForgotPasswordRequestDto;
import com.polet.panoltli.dto.GoogleAuthRequestDto;
import com.polet.panoltli.dto.LoginRequestDto;
import com.polet.panoltli.dto.LoginResponseDto;
import com.polet.panoltli.dto.RegisterRequestDto;
import com.polet.panoltli.dto.ResetPasswordRequestDto;
import com.polet.panoltli.dto.VerifyOtpRequestDto;
import com.polet.panoltli.exception.InvalidGoogleTokenException;
import com.polet.panoltli.service.AuthService;
import com.polet.panoltli.service.GoogleAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticación",
        description = "Registro, verificación OTP, inicio de sesión, recuperación de contraseña y Google Sign-In")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final GoogleAuthService googleAuthService;

    @Operation(summary = "Registrar usuario",
            description = "Crea la cuenta y envía un código OTP de 6 dígitos al correo indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro exitoso; OTP enviado",
                    content = @Content(mediaType = MediaType.TEXT_PLAIN_VALUE,
                            schema = @Schema(implementation = String.class,
                                    example = "Registro exitoso. Verifique su correo electronico."))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o correo ya registrado",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error al enviar el correo",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody RegisterRequestDto request) {
        authService.register(request);
        return ResponseEntity.ok("Registro exitoso. Verifique su correo electronico.");
    }

    @Operation(summary = "Verificar OTP",
            description = "Valida el código OTP y devuelve el JWT de acceso.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cuenta verificada; JWT emitido",
                    content = @Content(schema = @Schema(implementation = LoginResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "OTP inválido, expirado o usuario no encontrado",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/verify-otp")
    public ResponseEntity<LoginResponseDto> verifyOtp(@Valid @RequestBody VerifyOtpRequestDto request) {
        LoginResponseDto response = authService.verifyOtp(request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Iniciar sesión",
            description = "Autentica con correo y contraseña y devuelve el JWT.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login correcto",
                    content = @Content(schema = @Schema(implementation = LoginResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Credenciales inválidas o cuenta no verificada",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        LoginResponseDto response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    // --- RECUPERACIÓN DE CONTRASEÑA POR CORREO ---

    // Paso 1: pedir el código. Respuesta genérica siempre: no revela
    // si el correo está registrado. Ruta pública (permitAll en SecurityConfig).
    @Operation(summary = "Solicitar recuperación de contraseña",
            description = "Envía un OTP al correo si está registrado. Respuesta genérica para no revelar cuentas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Solicitud procesada",
                    content = @Content(mediaType = MediaType.TEXT_PLAIN_VALUE,
                            schema = @Schema(implementation = String.class,
                                    example = "Si el correo está registrado, recibirás un código de recuperación."))),
            @ApiResponse(responseCode = "400", description = "Correo inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@Valid @RequestBody ForgotPasswordRequestDto request) {
        String message = authService.forgotPassword(request);
        return ResponseEntity.ok(message);
    }

    // Paso 2: código + contraseña nueva. El código se invalida al usarse.
    @Operation(summary = "Restablecer contraseña",
            description = "Valida el OTP y cambia la contraseña. El código queda invalidado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contraseña actualizada",
                    content = @Content(mediaType = MediaType.TEXT_PLAIN_VALUE,
                            schema = @Schema(implementation = String.class,
                                    example = "Contraseña actualizada. Ya puedes iniciar sesión."))),
            @ApiResponse(responseCode = "400", description = "OTP incorrecto o expirado",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@Valid @RequestBody ResetPasswordRequestDto request) {
        authService.resetPassword(request);
        return ResponseEntity.ok("Contraseña actualizada. Ya puedes iniciar sesión.");
    }

    // Reenvío del código OTP de verificación de registro, para cuentas
    // que ya existen y todavía no se verificaron (antes fallaba porque
    // reutilizaba el registro, que rechaza correos ya registrados).
    @Operation(summary = "Reenviar OTP de verificación",
            description = "Reenvía el código de verificación a una cuenta registrada aún no verificada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OTP reenviado",
                    content = @Content(mediaType = MediaType.TEXT_PLAIN_VALUE,
                            schema = @Schema(implementation = String.class,
                                    example = "Nuevo código OTP enviado a tu correo."))),
            @ApiResponse(responseCode = "400", description = "Usuario no encontrado o ya verificado",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/resend-otp")
    public ResponseEntity<String> resendOtp(@Valid @RequestBody ForgotPasswordRequestDto request) {
        return ResponseEntity.ok(authService.resendOtp(request.getEmail()));
    }

    // --- NUEVO ENDPOINT PARA GOOGLE SIGN-IN ---
    @Operation(summary = "Iniciar sesión con Google",
            description = "Valida el ID token de Google, registra al usuario si no existe y devuelve el JWT.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticación correcta",
                    content = @Content(schema = @Schema(implementation = LoginResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "idToken ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token de Google no verificable",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @PostMapping("/google")
    public ResponseEntity<LoginResponseDto> authenticateWithGoogle(
            @Valid @RequestBody GoogleAuthRequestDto request) {
        GoogleIdToken.Payload payload;
        try {
            // 1. Validamos el token utilizando GoogleAuthService
            payload = googleAuthService.verifyToken(request.getIdToken());
        } catch (Exception e) {
            throw new InvalidGoogleTokenException("Token de Google inválido o expirado");
        }

        // 2. Autenticamos o registramos automáticamente al usuario y generamos su JWT
        LoginResponseDto response = authService.authenticateOrRegisterGoogleUser(
                payload.getEmail(), (String) payload.get("name"));

        return ResponseEntity.ok(response);
    }
}
