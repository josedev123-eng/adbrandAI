package com.adbrand.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Datos del servidor de IA. Se leen de application.properties, que a su vez los toma del .env.
@ConfigurationProperties(prefix = "ia")
public record IaProperties(
        String baseUrl,
        String apiKey,
        String model,
        String chatPath,
        int timeoutSeconds,
        boolean mock,
        String reasoningEffort) {

    // Gemini "piensa" mucho por defecto y un anuncio (3 redes x 4 opciones) pasaba el tiempo de espera:
    // con Google se pide poco razonamiento salvo que el .env diga otra cosa (AI_REASONING_EFFORT).
    public String esfuerzoRazonamiento() {
        if (reasoningEffort != null && !reasoningEffort.isBlank()) {
            return "ninguno".equalsIgnoreCase(reasoningEffort.trim()) ? null : reasoningEffort.trim();
        }
        return baseUrl != null && baseUrl.contains("generativelanguage.googleapis.com") ? "low" : null;
    }
}