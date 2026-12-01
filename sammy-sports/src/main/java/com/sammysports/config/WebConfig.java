package com.sammysports.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final com.sammysports.api.ImagenService imagenes;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns(
                "/api/auth/me",
                "/api/pedidos/**",
                "/api/cotizaciones",
                "/api/metodos-pago",
                "/api/diagnostico",
                "/api/admin/**",
                "/admin/*.html");
    }

    /** Fotos subidas desde el panel: se sirven desde la carpeta sammy.uploads.dir (fuera del jar). */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(imagenes.raiz().toUri().toString().replaceAll("/?$", "/"));
    }
}
