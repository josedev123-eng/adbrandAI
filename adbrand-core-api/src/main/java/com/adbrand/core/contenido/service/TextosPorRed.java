package com.adbrand.core.contenido.service;

import com.adbrand.core.contenido.dto.RedSocial;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

// HU 10 (V79): el anuncio escrito para cada red se guarda como JSON {"FACEBOOK": "...", "WHATSAPP": "..."}.
public final class TextosPorRed {

    private static final ObjectMapper JSON = new ObjectMapper();

    private TextosPorRed() {
    }

    public static String aJson(Map<String, String> textos) {
        return textos == null || textos.isEmpty() ? null : JSON.writeValueAsString(textos);
    }

    public static Map<RedSocial, String> leer(String json) {
        Map<RedSocial, String> textos = new LinkedHashMap<>();
        if (json == null || json.isBlank()) {
            return textos;
        }
        try {
            JsonNode raiz = JSON.readTree(json);
            for (RedSocial red : RedSocial.values()) {
                String texto = raiz.path(red.name()).asText("");
                if (!texto.isBlank()) {
                    textos.put(red, texto);
                }
            }
        } catch (RuntimeException ex) {
            // Un JSON dañado no debe romper "Listo para publicar": se queda con el texto principal.
        }
        return textos;
    }
}
