package com.polet.panoltli.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Panoltli API",
                version = "1.0.0",
                description = """
                        API REST de Panoltli, traductor de Lengua de Señas Mexicana (LSM).

                        - Autenticación por JWT (Bearer) obtenido en `POST /api/v1/auth/login`.
                        - El traductor en tiempo real usa WebSocket (`ws://<host>:8080/ws/frames`)
                          y no forma parte de este contrato REST.
                        """,
                contact = @Contact(name = "Equipo Panoltli", email = "soporte@panoltli.com"),
                license = @License(name = "Uso académico")
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Desarrollo local"),
                @Server(url = "https://panoltli-api.onrender.com", description = "Producción (ajustar URL)")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Pega el JWT devuelto por /api/v1/auth/login (sin la palabra Bearer)."
)
public class OpenApiConfig {
}
