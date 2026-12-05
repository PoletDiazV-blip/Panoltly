package com.polet.panoltli.controller;

import com.polet.panoltli.dto.WelcomeResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@Tag(name = "Sistema", description = "Estado y bienvenida de la API")
@SecurityRequirement(name = "bearerAuth")
@RestController
public class HomeController {

    @Operation(summary = "Bienvenida / health check",
            description = "Verifica que el servicio esté en línea.")
    @ApiResponse(responseCode = "200", description = "Servicio en línea",
            content = @Content(schema = @Schema(implementation = WelcomeResponseDto.class)))
    @GetMapping("/")
    public ResponseEntity<WelcomeResponseDto> bienvenida() {
        return ResponseEntity.ok(new WelcomeResponseDto(
                "Panoltli API",
                "ONLINE",
                "Bienvenido a la API de Panoltli. El servicio está corriendo correctamente.",
                LocalDateTime.now()
        ));
    }
}
