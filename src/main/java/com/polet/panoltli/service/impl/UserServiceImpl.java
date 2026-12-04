package com.polet.panoltli.service.impl;

import com.polet.panoltli.dto.ChangePasswordRequestDto;
import com.polet.panoltli.dto.UserProfileResponseDto;
import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.exception.ResourceNotFoundException;
import com.polet.panoltli.repository.UserRepository;
import com.polet.panoltli.service.UserService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponseDto getMyProfile(UUID userId) {
        log.info("Consultando perfil propio del usuario ID: {}", userId);
        return buildProfileResponse(findUserOrThrow(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponseDto getUserProfile(UUID userId) {
        log.info("Consultando perfil del usuario ID: {}", userId);
        return buildProfileResponse(findUserOrThrow(userId));
    }

    @Override
    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequestDto request) {
        log.info("Solicitud de cambio de contraseña para usuario ID: {}", userId);

        UserEntity user = findUserOrThrow(userId);

        // 1. Verificar que la contraseña actual sea correcta
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            log.warn("Contraseña actual incorrecta para usuario ID: {}", userId);
            throw new BadCredentialsException("La contraseña actual es incorrecta");
        }

        // 2. Evitar que la "nueva" sea igual a la actual
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser diferente a la actual");
        }

        // 3. Hashear la nueva y guardar
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        log.info("Contraseña actualizada correctamente para usuario ID: {}", userId);
    }

    // ===== Helpers privados (DRY: no repetir lógica) =====

    private UserEntity findUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario con ID " + userId + " no encontrado"));
    }

    private UserProfileResponseDto buildProfileResponse(UserEntity user) {
        return new UserProfileResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }
}