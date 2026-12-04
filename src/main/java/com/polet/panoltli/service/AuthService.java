package com.polet.panoltli.service;

import com.polet.panoltli.dto.ForgotPasswordRequestDto;
import com.polet.panoltli.dto.LoginRequestDto;
import com.polet.panoltli.dto.LoginResponseDto;
import com.polet.panoltli.dto.RegisterRequestDto;
import com.polet.panoltli.dto.ResetPasswordRequestDto;
import com.polet.panoltli.dto.VerifyOtpRequestDto;

public interface AuthService {
    String register(RegisterRequestDto request);
    LoginResponseDto verifyOtp(VerifyOtpRequestDto request);
    LoginResponseDto login(LoginRequestDto request);
    LoginResponseDto authenticateOrRegisterGoogleUser(String email, String name);

    /**
     * Paso 1 de la recuperación de contraseña: si el correo existe, genera
     * un OTP y lo envía por correo. Si no existe, devuelve el mismo mensaje
     * genérico (no revela si el correo está registrado).
     */
    String forgotPassword(ForgotPasswordRequestDto request);

    /**
     * Paso 2 de la recuperación de contraseña: valida el OTP y cambia la
     * contraseña. El OTP se limpia después de usarse (no reutilizable).
     */
    void resetPassword(ResetPasswordRequestDto request);

    /**
     * Reenvía el código OTP de verificación de registro a un usuario que
     * ya existe y todavía no verificó su cuenta.
     */
    String resendOtp(String email);
}
