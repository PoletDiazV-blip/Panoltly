package com.polet.panoltli.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiVersioningConfig implements WebMvcConfigurer {
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        // Antepone /api/v1 automáticamente solo a los controladores REST del proyecto
        // (excluye a los controladores internos de springdoc/OpenAPI para no moverlos).
        // HomeController se excluye para mantener el mensaje de bienvenida en "/".
        configurer.addPathPrefix("/api/v1", c ->
                c.isAnnotationPresent(RestController.class)
                        && c.getPackage().getName().startsWith("com.polet.panoltli")
                        && !c.getSimpleName().equals("HomeController"));
    }
}
