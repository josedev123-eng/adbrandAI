package com.adbrand.core.ia.service;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

// Ayudas para leer el JSON que devuelven las IA de texto, que no siempre viene "limpio".
public final class JsonDeIa {

    private static final ObjectMapper LECTOR = new ObjectMapper();

    private JsonDeIa() {
    }

    // Algunas IA (por ejemplo Gemini) envuelven el JSON en un bloque ```json ... ```; se quita antes de leerlo.
    public static String sinBloqueMarkdown(String respuesta) {
        String texto = respuesta == null ? "" : respuesta.strip();
        if (texto.startsWith("```")) {
            texto = texto.replaceFirst("^```[a-zA-Z]*\\s*", "");
            texto = texto.replaceFirst("\\s*```$", "");
        }
        // Algunos modelos escriben algo antes o después del JSON ("Aquí tienes: {...} ¡Éxitos!"): se toma solo el
        // objeto, para no tener que pedir los textos de uno en uno (eso hacía que crear un anuncio pasara de 3 min).
        if (!texto.startsWith("{") && !texto.startsWith("[")) {
            int inicio = texto.indexOf('{');
            int fin = texto.lastIndexOf('}');
            if (inicio >= 0 && fin > inicio) {
                texto = texto.substring(inicio, fin + 1);
            }
        }
        return texto;
    }

    // Un campo de texto de la raíz del JSON ({"usoFoto": "ESCENA", ...}); null si no vino o no es JSON.
    public static String campo(String respuesta, String clave) {
        try {
            JsonNode valor = LECTOR.readTree(sinBloqueMarkdown(respuesta)).path(clave);
            return valor.isTextual() && !valor.asText().isBlank() ? valor.asText().strip() : null;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    // Un elemento de la lista: su texto y, si vino, un dato extra (por ejemplo la escena de la imagen).
    // HU 67: "titular" es el titular corto que la IA escribe aparte (null si no vino).
    // "otrasRedes": el mismo anuncio para las otras redes ({"FACEBOOK": "...", "WHATSAPP": "..."}); vacío si no vino.
    public record TextoConExtra(String texto, String extra, String titular, java.util.Map<String, String> otrasRedes) {
        public TextoConExtra(String texto, String extra) {
            this(texto, extra, null, java.util.Map.of());
        }

        public TextoConExtra(String texto, String extra, String titular) {
            this(texto, extra, titular, java.util.Map.of());
        }
    }

    // Lee una lista cuyos elementos pueden ser textos ("…") u objetos ({"texto": "…", "escena": "…"}).
    // Si no es JSON válido, devuelve una lista vacía.
    public static List<TextoConExtra> listaDeObjetos(String respuesta, String clave, String campoTexto,
                                                     String campoExtra) {
        List<TextoConExtra> elementos = new ArrayList<>();
        try {
            JsonNode raiz = LECTOR.readTree(sinBloqueMarkdown(respuesta));
            JsonNode lista = raiz.isArray() ? raiz : raiz.get(clave);
            if (lista == null || !lista.isArray()) {
                return elementos;
            }
            for (JsonNode elemento : lista) {
                String texto = elemento.isObject() ? elemento.path(campoTexto).asText("") : elemento.asText("");
                String extra = elemento.isObject() ? elemento.path(campoExtra).asText("") : "";
                String titular = elemento.isObject() ? elemento.path("titular").asText("") : "";
                java.util.Map<String, String> otras = new java.util.LinkedHashMap<>();
                JsonNode nodoOtras = elemento.isObject() ? elemento.path("otrasRedes") : null;
                if (nodoOtras != null && nodoOtras.isObject()) {
                    for (String red : java.util.List.of("INSTAGRAM", "FACEBOOK", "WHATSAPP")) {
                        String version = nodoOtras.path(red).asText("");
                        if (!version.isBlank()) {
                            otras.put(red, version.strip());
                        }
                    }
                }
                if (!texto.isBlank()) {
                    elementos.add(new TextoConExtra(texto.strip(), extra.isBlank() ? null : extra.strip(),
                            titular.isBlank() ? null : titular.strip(), otras));
                }
            }
        } catch (RuntimeException ex) {
            // No era JSON: quien llama decide qué hacer.
        }
        return elementos;
    }

    // Lee una lista de textos: {"opciones": [...]} o directamente [...]. Si no es JSON válido, devuelve una lista vacía.
    public static List<String> listaDeTextos(String respuesta, String clave) {
        List<String> textos = new ArrayList<>();
        try {
            JsonNode raiz = LECTOR.readTree(sinBloqueMarkdown(respuesta));
            JsonNode lista = raiz.isArray() ? raiz : raiz.get(clave);
            if (lista == null || !lista.isArray()) {
                return textos;
            }
            for (JsonNode elemento : lista) {
                String texto = elemento.isTextual() ? elemento.asText().strip() : "";
                if (!texto.isEmpty()) {
                    textos.add(texto);
                }
            }
        } catch (RuntimeException ex) {
            // No era JSON: quien llama decide qué hacer (por ejemplo, pedir los textos de uno en uno).
        }
        return textos;
    }
}
