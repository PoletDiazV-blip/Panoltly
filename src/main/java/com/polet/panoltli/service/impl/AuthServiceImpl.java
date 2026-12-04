package com.polet.panoltli.service.impl;

import com.polet.panoltli.config.JwtUtil;
import com.polet.panoltli.dto.ForgotPasswordRequestDto;
import com.polet.panoltli.dto.LoginRequestDto;
import com.polet.panoltli.dto.LoginResponseDto;
import com.polet.panoltli.dto.RegisterRequestDto;
import com.polet.panoltli.dto.ResetPasswordRequestDto;
import com.polet.panoltli.dto.VerifyOtpRequestDto;
import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.repository.UserRepository;
import com.polet.panoltli.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final int OTP_VALIDITY_MINUTES = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final JavaMailSender mailSender;
    private final UserDetailsService userDetailsService;

    @Value("${app.brevo.from-email}")
    private String fromEmail;

    // ---------- Helpers compartidos de OTP y correo ----------

    /**
     * Genera un código de 6 dígitos con SecureRandom (criptográficamente
     * seguro). Nunca usar java.util.Random para códigos de seguridad.
     */
    private String generateOtp() {
        return String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
    }

    /**
     * Envía un correo con el código OTP. Los mensajes de error son
     * genéricos a propósito: no se filtran detalles del servidor de
     * correo en las respuestas de la API.
     */
    private void sendOtpEmail(String to, String name, String otp, String subject, String intro) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(
                    "Estimado/a " + name + ",\n\n" +
                            intro + "\n\n" +
                            "Su código de un solo uso (OTP) es:\n" +
                            otp + "\n\n" +
                            "Este código es confidencial y tiene un tiempo de validez de 10 minutos. Por seguridad, no lo comparta con nadie.\n\n" +
                            "Si usted no solicitó este código, por favor ignore este mensaje.\n\n" +
                            "Atentamente,\n" +
                            "Equipo de Soporte de Panoltli"
            );

            mailSender.send(message);
        } catch (org.springframework.mail.MailAuthenticationException e) {
            throw new RuntimeException("Fallo de autenticación con el servidor de correo");
        } catch (org.springframework.mail.MailSendException e) {
            throw new RuntimeException("Error al enviar el correo");
        } catch (Exception e) {
            throw new RuntimeException("Error inesperado al enviar el correo con el código");
        }
    }

    // ---------- Registro y login (sin cambios de comportamiento) ----------

    @Override
    public String register(RegisterRequestDto request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Este correo electronico ya se encuentra registrado");
        }

        String otp = generateOtp();

        UserEntity user = new UserEntity();
        user.setName(request.getName());
        user.setUsername(request.getEmail());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(OTP_VALIDITY_MINUTES));
        user.setEnabled(false);

        userRepository.save(user);

        sendOtpEmail(
                user.getEmail(),
                user.getName(),
                otp,
                "Codigo de verificacion - Panoltli",
                "Hemos recibido una solicitud de registro en Panoltli asociada a esta direccion de correo electronico."
        );

        return "Registro exitoso. Verifique su correo electronico.";
    }

    @Override
    public LoginResponseDto verifyOtp(VerifyOtpRequestDto request) {
        UserEntity user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (user.getOtpCode() == null || !user.getOtpCode().equals(request.getOtp())) {
            throw new BadCredentialsException("Codigo OTP invalido");
        }

        if (user.getOtpExpiry() != null && user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new BadCredentialsException("El codigo OTP ha expirado");
        }

        user.setEnabled(true);
        user.setOtpCode(null);
        user.setOtpExpiry(null);
        userRepository.save(user);

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);
        return new LoginResponseDto(token, user.getName(), user.getEmail());
    }

    @Override
    public LoginResponseDto login(LoginRequestDto request) {
        UserEntity user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Credenciales invalidas"));

        if (!user.isEnabled()) {
            throw new BadCredentialsException("La cuenta no esta verificada con OTP");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Credenciales invalidas");
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);
        return new LoginResponseDto(token, user.getName(), user.getEmail());
    }

    @Override
    public LoginResponseDto authenticateOrRegisterGoogleUser(String email, String name) {
        // 1. Buscamos si el usuario ya existe en la base de datos por su correo
        UserEntity user = userRepository.findByEmail(email).orElseGet(() -> {
            // Si no existe, lo registramos automáticamente con los datos de Google
            UserEntity newUser = new UserEntity();
            newUser.setName(name);
            newUser.setUsername(email);
            newUser.setEmail(email);
            // Como entra por Google, no requiere contraseña tradicional ni OTP inicial
            newUser.setPassword(passwordEncoder.encode(java.util.UUID.randomUUID().toString()));
            newUser.setEnabled(true); // Ya viene verificado por Google
            return userRepository.save(newUser);
        });

        // 2. Cargamos los UserDetails y generamos el token JWT exactamente igual que en el login tradicional
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);

        // 3. Devolvemos el DTO de respuesta con el token y los datos del usuario
        return new LoginResponseDto(token, user.getName(), user.getEmail());
    }

    // ---------- Recuperación de contraseña por correo ----------

    @Override
    public String forgotPassword(ForgotPasswordRequestDto request) {
        // Respuesta genérica en ambos casos: no revelar si el correo
        // está registrado o no (evita enumerar cuentas).
        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            String otp = generateOtp();
            user.setOtpCode(otp);
            user.setOtpExpiry(LocalDateTime.now().plusMinutes(OTP_VALIDITY_MINUTES));
            userRepository.save(user);

            sendOtpEmail(
                    user.getEmail(),
                    user.getName(),
                    otp,
                    "Recuperacion de contrasena - Panoltli",
                    "Hemos recibido una solicitud para restablecer la contraseña de su cuenta de Panoltli."
            );
        });

        return "Si el correo está registrado, recibirás un código de recuperación.";
    }

    @Override
    public void resetPassword(ResetPasswordRequestDto request) {
        // El mismo mensaje para correo inexistente, código incorrecto o
        // código expirado: no revelar cuál de los tres fue.
        UserEntity user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Código incorrecto o expirado"));

        if (user.getOtpCode() == null || !user.getOtpCode().equals(request.getOtp())) {
            throw new BadCredentialsException("Código incorrecto o expirado");
        }

        if (user.getOtpExpiry() != null && user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new BadCredentialsException("El código ha expirado");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        // El código se limpia después de usarse: no es reutilizable.
        user.setOtpCode(null);
        user.setOtpExpiry(null);
        userRepository.save(user);
    }

    @Override
    public String resendOtp(String email) {
        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (user.isEnabled()) {
            throw new RuntimeException("La cuenta ya está verificada. Inicia sesión.");
        }

        String otp = generateOtp();
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(OTP_VALIDITY_MINUTES));
        userRepository.save(user);

        sendOtpEmail(
                user.getEmail(),
                user.getName(),
                otp,
                "Codigo de verificacion - Panoltli",
                "Hemos recibido una solicitud para reenviar su código de verificación en Panoltli."
        );

        return "Nuevo código OTP enviado a tu correo.";
    }
}
