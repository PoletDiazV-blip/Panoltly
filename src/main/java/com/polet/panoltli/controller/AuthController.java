package com.polet.panoltli.controller;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.polet.panoltli.dto.ForgotPasswordRequestDto;
import com.polet.panoltli.dto.LoginRequestDto;
import com.polet.panoltli.dto.LoginResponseDto;
import com.polet.panoltli.dto.RegisterRequestDto;
import com.polet.panoltli.dto.ResetPasswordRequestDto;
import com.polet.panoltli.dto.VerifyOtpRequestDto;
import com.polet.panoltli.service.AuthService;
import com.polet.panoltli.service.GoogleAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final GoogleAuthService googleAuthService;

    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody RegisterRequestDto request) {
        authService.register(request);
        return ResponseEntity.ok("Registro exitoso. Verifique su correo electronico.");
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<LoginResponseDto> verifyOtp(@Valid @RequestBody VerifyOtpRequestDto request) {
        LoginResponseDto response = authService.verifyOtp(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        LoginResponseDto response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    // --- RECUPERACIÓN DE CONTRASEÑA POR CORREO ---

    // Paso 1: pedir el código. Respuesta genérica siempre: no revela
    // si el correo está registrado. Ruta pública (permitAll en SecurityConfig).
    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@Valid @RequestBody ForgotPasswordRequestDto request) {
        String message = authService.forgotPassword(request);
        return ResponseEntity.ok(message);
    }

    // Paso 2: código + contraseña nueva. El código se invalida al usarse.
    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@Valid @RequestBody ResetPasswordRequestDto request) {
        authService.resetPassword(request);
        return ResponseEntity.ok("Contraseña actualizada. Ya puedes iniciar sesión.");
    }

    // Reenvío del código OTP de verificación de registro, para cuentas
    // que ya existen y todavía no se verificaron (antes fallaba porque
    // reutilizaba el registro, que rechaza correos ya registrados).
    @PostMapping("/resend-otp")
    public ResponseEntity<String> resendOtp(@Valid @RequestBody ForgotPasswordRequestDto request) {
        String message = authService.resendOtp(request.getEmail());
        return ResponseEntity.ok(message);
    }

    // --- NUEVO ENDPOINT PARA GOOGLE SIGN-IN ---
    @PostMapping("/google")
    public ResponseEntity<LoginResponseDto> authenticateWithGoogle(@RequestBody Map<String, String> request) {
        String idToken = request.get("idToken");

        if (idToken == null || idToken.isEmpty()) {
            return ResponseEntity.badRequest().body(null);
        }

        try {
            // 1. Validamos el token utilizando GoogleAuthService
            GoogleIdToken.Payload payload = googleAuthService.verifyToken(idToken);

            String email = payload.getEmail();
            String name = (String) payload.get("name");

            // 2. Autenticamos o registramos automáticamente al usuario y generamos su JWT
            LoginResponseDto response = authService.authenticateOrRegisterGoogleUser(email, name);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(401).body(null);
        }
    }
}
