package com.adbrand.core.notificacion.recordatorio;

import com.adbrand.core.notificacion.entity.TipoNotificacion;
import com.adbrand.core.notificacion.service.AvisosUsuario;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// HU 49: cada mañana (8:00, hora de Lima) recuerda lo que la empresa tiene programado para publicar ese día:
// push al celular, campanita y, si no tiene la app, correo. Respeta "Preferencias de avisos" (recordatorios).
@Component
public class ProgramadorPublicarHoy {

    private static final Logger log = LoggerFactory.getLogger(ProgramadorPublicarHoy.class);
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final JdbcTemplate jdbc;
    private final AvisosUsuario avisos;

    public ProgramadorPublicarHoy(JdbcTemplate jdbc, AvisosUsuario avisos) {
        this.jdbc = jdbc;
        this.avisos = avisos;
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "America/Lima")
    public void alAmanecer() {
        recordar(LocalDate.now(LIMA));
    }

    // Devuelve a cuántas empresas se les recordó.
    public int recordar(LocalDate hoy) {
        Map<Long, List<String>> porEmpresa = new LinkedHashMap<>();
        jdbc.query("""
                SELECT usuario_id, titulo, to_char(hora, 'HH24:MI') AS hora, red_social FROM publicacion_programada
                WHERE fecha = ? AND estado = 'PROGRAMADA' ORDER BY usuario_id, hora""",
                fila -> {
                    String red = fila.getString("red_social");
                    String linea = fila.getString("titulo") + " a las " + fila.getString("hora")
                            + (red == null ? "" : " (" + red.charAt(0) + red.substring(1).toLowerCase() + ")");
                    porEmpresa.computeIfAbsent(fila.getLong("usuario_id"), id -> new java.util.ArrayList<>()).add(linea);
                }, hoy);
        porEmpresa.forEach((usuarioId, lineas) -> {
            String titulo = lineas.size() == 1 ? "Hoy toca publicar" : "Hoy tienes " + lineas.size() + " publicaciones";
            String cuerpo = String.join(" · ", lineas);
            Map<String, String> datos = new LinkedHashMap<>();
            datos.put("type", TipoNotificacion.CAMPANA.valor());
            avisos.avisar(usuarioId, "PUBLICAR_HOY", TipoNotificacion.CAMPANA, titulo, cuerpo, "calendario", false, datos);
        });
        if (!porEmpresa.isEmpty()) {
            log.info("Recordatorio de publicar hoy: {} empresa(s).", porEmpresa.size());
        }
        return porEmpresa.size();
    }
}
