package com.adbrand.core.notificacion.service;

import com.adbrand.core.notificacion.entity.TipoNotificacion;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Notificaciones a la empresa, por los tres canales:
//   1) la campanita 🔔 de la web (siempre queda guardado en aviso_usuario);
//   2) push al celular con Firebase (si tiene la app y sus preferencias lo permiten);
//   3) correo por Gmail si el aviso es importante (pago, suscripción, tokens, cuenta) o si no le llegó al celular.
// Nunca rompe lo que lo llamó: si un canal falla, solo queda en el log.
@Service
public class AvisosUsuario {

    private static final Logger log = LoggerFactory.getLogger(AvisosUsuario.class);

    public record Aviso(Long id, String tipo, String titulo, String cuerpo, String pantalla, boolean leido,
                        LocalDateTime fecha) {
    }

    public record Bandeja(long sinLeer, List<Aviso> avisos) {
    }

    private final JdbcTemplate jdbc;
    private final ServicioNotificaciones push;
    private final ServicioCorreo correo;
    private final ServicioPreferenciasNotificacion preferencias;
    private final String urlWeb;

    public AvisosUsuario(JdbcTemplate jdbc, ServicioNotificaciones push, ServicioCorreo correo,
                         ServicioPreferenciasNotificacion preferencias,
                         @Value("${app.url-web:http://localhost:5173}") String urlWeb) {
        this.jdbc = jdbc;
        this.push = push;
        this.correo = correo;
        this.preferencias = preferencias;
        this.urlWeb = urlWeb == null ? "" : urlWeb.replaceAll("/+$", "");
    }

    // Aviso completo: campanita, push y (si corresponde) correo. "tipoAviso": para la campanita (TOKENS, PAGO…).
    public void avisar(Long usuarioId, String tipoAviso, TipoNotificacion tipoPush, String titulo, String cuerpo,
                       String pantalla, boolean importante, Map<String, String> datos) {
        int enviados = 0;
        try {
            Map<String, String> payload = new java.util.LinkedHashMap<>(datos == null ? Map.of() : datos);
            payload.putIfAbsent("type", tipoPush.valor());
            enviados = push.enviarAUsuario(usuarioId, titulo, cuerpo, payload);
        } catch (RuntimeException ex) {
            log.warn("No se pudo mandar el push a la empresa {}: {}", usuarioId, ex.getMessage());
        }
        despuesDelPush(usuarioId, tipoAviso, tipoPush, titulo, cuerpo, pantalla, importante, enviados);
    }

    // Confirmaciones (por ejemplo, "prepararemos tu anuncio"): campanita y celular, sin correo.
    public void campanitaYPush(Long usuarioId, String tipoAviso, TipoNotificacion tipoPush, String titulo, String cuerpo,
                               String pantalla) {
        try {
            Map<String, String> datos = new java.util.LinkedHashMap<>();
            datos.put("type", tipoPush.valor());
            push.enviarAUsuario(usuarioId, titulo, cuerpo, datos);
        } catch (RuntimeException ex) {
            log.warn("No se pudo mandar el push a la empresa {}: {}", usuarioId, ex.getMessage());
        }
        despuesDelPush(usuarioId, tipoAviso, tipoPush, titulo, cuerpo, pantalla, false, 1);
    }

    // Para quien ya mandó el push por su cuenta: guarda el aviso en la campanita y manda el correo si hace falta.
    public void despuesDelPush(Long usuarioId, String tipoAviso, TipoNotificacion tipoPush, String titulo, String cuerpo,
                               String pantalla, boolean importante, int pushEnviados) {
        try {
            jdbc.update("INSERT INTO aviso_usuario (usuario_id, tipo, titulo, cuerpo, pantalla) VALUES (?, ?, ?, ?, ?)",
                    usuarioId, tipoAviso, recortar(titulo, 150), recortar(cuerpo, 500), pantalla);
        } catch (RuntimeException ex) {
            log.warn("No se pudo guardar el aviso de la empresa {}: {}", usuarioId, ex.getMessage());
        }
        boolean permitido = tipoPush == TipoNotificacion.SISTEMA || preferencias.permite(usuarioId, tipoPush);
        if (permitido && (importante || pushEnviados == 0)) {
            enviarCorreo(usuarioId, titulo, cuerpo, pantalla);
        }
    }

    private void enviarCorreo(Long usuarioId, String titulo, String cuerpo, String pantalla) {
        try {
            List<Map<String, Object>> filas = jdbc.queryForList(
                    "SELECT correo, nombre_empresa FROM usuario WHERE id = ?", usuarioId);
            if (filas.isEmpty() || filas.get(0).get("correo") == null) {
                return;
            }
            String empresa = String.valueOf(filas.get(0).getOrDefault("nombre_empresa", ""));
            String enlace = urlWeb + "/" + (pantalla == null ? "inicio" : RUTAS.getOrDefault(pantalla, "inicio"));
            correo.enviar(String.valueOf(filas.get(0).get("correo")), "AdBrand.AI: " + titulo, """
                    Hola, %s:

                    %s

                    Entra a AdBrand.AI: %s

                    El equipo de AdBrand.AI
                    (Puedes elegir qué avisos recibir en Mi cuenta → Avisos, en la web, o en la app → Cuenta → Preferencias de avisos.)""".formatted(empresa, cuerpo, enlace));
        } catch (RuntimeException ex) {
            log.warn("No se pudo mandar el correo de aviso a la empresa {}: {}", usuarioId, ex.getMessage());
        }
    }

    // Las mismas direcciones que la web (App.jsx).
    private static final Map<String, String> RUTAS = Map.of(
            "inicio", "inicio", "misAnuncios", "mis-anuncios", "calendario", "calendario", "planes", "planes",
            "cuenta", "mi-cuenta", "anuncio", "crear-anuncio");

    // Los avisos que dejó Django (decisión del moderador): cada minuto se mandan al celular y, si no llegaron a
    // ninguno y así lo pidió Django, por correo. Devuelve cuántos se procesaron.
    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public int enviarPendientes() {
        List<Map<String, Object>> pendientes = jdbc.queryForList("""
                SELECT id, usuario_id, tipo, titulo, cuerpo, pantalla, correo_si_no_llega FROM aviso_usuario
                WHERE push_pendiente ORDER BY id LIMIT 50""");
        for (Map<String, Object> aviso : pendientes) {
            Long usuarioId = ((Number) aviso.get("usuario_id")).longValue();
            String titulo = String.valueOf(aviso.get("titulo"));
            String cuerpo = String.valueOf(aviso.get("cuerpo"));
            String pantalla = (String) aviso.get("pantalla");
            int enviados = 0;
            try {
                Map<String, String> datos = new java.util.LinkedHashMap<>();
                datos.put("type", TipoNotificacion.SISTEMA.valor());
                datos.put("aviso", String.valueOf(aviso.get("tipo")));
                enviados = push.enviarAUsuario(usuarioId, titulo, cuerpo, datos);
            } catch (RuntimeException ex) {
                log.warn("No se pudo mandar el push pendiente {}: {}", aviso.get("id"), ex.getMessage());
            }
            if (enviados == 0 && Boolean.TRUE.equals(aviso.get("correo_si_no_llega"))) {
                enviarCorreo(usuarioId, titulo, cuerpo, pantalla);
            }
            jdbc.update("UPDATE aviso_usuario SET push_pendiente = FALSE WHERE id = ?", aviso.get("id"));
        }
        return pendientes.size();
    }

    @Transactional(readOnly = true)
    public Bandeja bandeja(Long usuarioId) {
        List<Aviso> avisos = jdbc.query("""
                SELECT id, tipo, titulo, cuerpo, pantalla, leido, fecha FROM aviso_usuario
                WHERE usuario_id = ? ORDER BY fecha DESC, id DESC LIMIT 30""",
                (rs, n) -> new Aviso(rs.getLong("id"), rs.getString("tipo"), rs.getString("titulo"), rs.getString("cuerpo"),
                        rs.getString("pantalla"), rs.getBoolean("leido"), toLocal(rs.getTimestamp("fecha"))),
                usuarioId);
        Long sinLeer = jdbc.queryForObject(
                "SELECT count(*) FROM aviso_usuario WHERE usuario_id = ? AND NOT leido", Long.class, usuarioId);
        return new Bandeja(sinLeer == null ? 0 : sinLeer, avisos);
    }

    @Transactional
    public void marcarLeido(Long usuarioId, Long avisoId) {
        jdbc.update("UPDATE aviso_usuario SET leido = TRUE WHERE id = ? AND usuario_id = ?", avisoId, usuarioId);
    }

    @Transactional
    public void marcarTodos(Long usuarioId) {
        jdbc.update("UPDATE aviso_usuario SET leido = TRUE WHERE usuario_id = ? AND NOT leido", usuarioId);
    }

    private static LocalDateTime toLocal(Timestamp fecha) {
        return fecha == null ? null : fecha.toLocalDateTime();
    }

    private static String recortar(String texto, int maximo) {
        if (texto == null) {
            return "";
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
