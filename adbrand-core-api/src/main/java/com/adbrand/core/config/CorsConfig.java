package com.adbrand.core.config;

import java.util.List;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

// Permite que la web del usuario (Vite, puerto 5173) llame a esta API.
// HU 22: es un filtro con el orden más alto, para que corra antes que FiltroJwt. Así el 401 del token
// también lleva las cabeceras CORS y el navegador muestra el error en vez de "Failed to fetch".
@Configuration
public class CorsConfig {

    // Despliegue: las webs permitidas vienen de cors.origenes (CORS_ORIGENES), separadas por coma.
    @Bean
    public FilterRegistrationBean<CorsFilter> filtroCors(
            @org.springframework.beans.factory.annotation.Value("${cors.origenes:http://localhost:5173}") String origenes) {
        CorsConfiguration reglas = new CorsConfiguration();
        reglas.setAllowedOrigins(java.util.Arrays.stream(origenes.split(",")).map(String::trim)
                .filter(origen -> !origen.isEmpty()).toList());
        reglas.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        reglas.setAllowedHeaders(List.of("Content-Type", "Authorization"));
        reglas.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", reglas);

        FilterRegistrationBean<CorsFilter> registro = new FilterRegistrationBean<>(new CorsFilter(fuente));
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registro;
    }
}
