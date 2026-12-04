package com.polet.panoltli.service;

import com.polet.panoltli.dto.ChangePasswordRequestDto;
import com.polet.panoltli.dto.UserProfileResponseDto;

import java.util.UUID;

/**
 * Contrato del servicio de usuarios.
 * Define QUÉ se puede hacer, no CÓMO (eso está en UserServiceImpl).
 */
public interface UserService {

    /**
     * Devuelve el perfil del usuario autenticado.
     * El ID se extrae del JWT en el controller.
     */
    UserProfileResponseDto getMyProfile(UUID userId);

    /**
     * Devuelve el perfil de un usuario por su ID.
     * Se mantiene por compatibilidad con el endpoint /{id}/profile existente.
     */
    UserProfileResponseDto getUserProfile(UUID userId);

    /**
     * Cambia la contraseña del usuario autenticado.
     * Verifica la contraseña actual antes de aplicar la nueva.
     */
    void changePassword(UUID userId, ChangePasswordRequestDto request);
}