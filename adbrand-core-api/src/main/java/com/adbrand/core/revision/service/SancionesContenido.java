package com.adbrand.core.revision.service;

import com.adbrand.core.revision.dto.ResultadoRevision;
import com.adbrand.core.shared.error.SolicitudInvalidaException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Moderación (V87): lo que el dueño escribe (su pedido a la IA) pasa por el mismo filtro que los textos generados.
// Si trae palabras prohibidas no se genera nada y queda anotado como infracción. Si insiste, la cuenta se suspende
// sola por unos días y se reactiva sola al terminar:
//   3 infracciones en 30 días -> 3 días · 5 -> 7 días · 8 o más -> 30 días.
@Service
public class SancionesContenido {

    // Notificaciones (campanita, push y correo). Opcional para las pruebas que arman el servicio a mano.
    private com.adbrand.core.notificacion.service.AvisosUsuario avisos;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAvisos(com.adbrand.core.notificacion.service.AvisosUsuario avisos) {
        this.avisos = avisos;
    }


    private static final Logger log = LoggerFactory.getLogger(SancionesContenido.class);
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.forLanguageTag("es-PE"));
    static final int DIAS_QUE_CUENTAN = 30;

    private final FiltroContenido filtro;
    private final JdbcTemplate jdbc;
    private final Clock reloj;

    @Autowired
    public SancionesContenido(FiltroContenido filtro, JdbcTemplate jdbc) {
        this(filtro, jdbc, Clock.system(LIMA));
    }

    public SancionesContenido(FiltroContenido filtro, JdbcTemplate jdbc, Clock reloj) {
        this.filtro = filtro;
        this.jdbc = jdbc;
        this.reloj = reloj;
    }

    // Cuántos días de suspensión tocan con esa cantidad de infracciones (0 = todavía no se suspende).
    static int diasDeSuspension(int infracciones) {
        if (infracciones >= 8) {
            return 30;
        }
        if (infracciones >= 5) {
            return 7;
        }
        return infracciones >= 3 ? 3 : 0;
    }

    // Revisa el pedido del dueño. Si trae algo prohibido: anota la infracción, suspende si corresponde y rechaza el
    // pedido con un mensaje claro (la infracción queda guardada aunque el pedido se rechace).
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = SolicitudInvalidaException.class)
    public void revisarPedido(Long usuarioId, String texto) {
        ResultadoRevision revision = filtro.revisar(texto);
        if (revision.aprobado()) {
            return;
        }
        String motivo = recortar(revision.motivoTexto(), 500);
        jdbc.update("INSERT INTO infraccion_contenido (usuario_id, texto, motivo) VALUES (?, ?, ?)",
                usuarioId, recortar(texto, 300), motivo);
        int infracciones = infraccionesRecientes(usuarioId);
        int dias = diasDeSuspension(infracciones);
        // Se suspende justo al llegar a cada tramo (3, 5, 8...), no en cada infracción.
        boolean llegaAlTramo = infracciones == 3 || infracciones == 5 || infracciones >= 8;
        if (dias > 0 && llegaAlTramo) {
            suspender(usuarioId, infracciones, dias);
            throw new SolicitudInvalidaException("CUENTA_SUSPENDIDA_AUTOMATICAMENTE",
                    "Tu pedido tiene palabras no permitidas y ya es la vez número " + infracciones
                            + ". Tu cuenta quedó suspendida por " + dias + " días.");
        }
        int faltan = infracciones < 3 ? 3 - infracciones : infracciones < 5 ? 5 - infracciones : 8 - infracciones;
        throw new SolicitudInvalidaException("PEDIDO_NO_PERMITIDO",
                "Tu pedido tiene palabras o productos que no están permitidos (" + motivo + "). Cámbialo y vuelve a "
                        + "intentar." + (faltan > 0 && faltan <= 2
                        ? " Si se repite " + (faltan == 1 ? "1 vez más" : faltan + " veces más")
                                + ", tu cuenta se suspenderá por unos días."
                        : ""));
    }

    int infraccionesRecientes(Long usuarioId) {
        Integer total = jdbc.queryForObject(
                "SELECT count(*) FROM infraccion_contenido WHERE usuario_id = ? AND fecha >= ?",
                Integer.class, usuarioId, OffsetDateTime.now(reloj).minusDays(DIAS_QUE_CUENTAN).toLocalDateTime());
        return total == null ? 0 : total;
    }

    private void suspender(Long usuarioId, int infracciones, int dias) {
        OffsetDateTime ahora = OffsetDateTime.now(reloj);
        OffsetDateTime hasta = ahora.plusDays(dias);
        String motivo = "Uso repetido de palabras o productos prohibidos (" + infracciones + " veces en "
                + DIAS_QUE_CUENTAN + " días). Se reactiva sola el " + DIA.format(hasta.atZoneSameInstant(LIMA)) + ".";
        jdbc.update("""
                UPDATE usuario SET estado = 'INACTIVO', motivo_suspension = ?, fecha_suspension = ?, suspendida_hasta = ?
                WHERE id = ?""", motivo, ahora, hasta, usuarioId);
        String empresa = jdbc.queryForList("SELECT nombre_empresa FROM usuario WHERE id = ?", String.class, usuarioId)
                .stream().findFirst().orElse("Empresa " + usuarioId);
        jdbc.update("""
                INSERT INTO alerta_admin (tipo, usuario_id, periodo, mensaje) VALUES ('SUSPENSION_AUTOMATICA', ?, ?, ?)
                ON CONFLICT (tipo, usuario_id, periodo) DO UPDATE SET mensaje = EXCLUDED.mensaje, leida = FALSE, fecha = now()""",
                usuarioId, LocalDate.now(reloj).toString().substring(0, 7),
                recortar(empresa + " fue suspendida " + dias + " días automáticamente: " + motivo, 300));
        log.info("Empresa {} suspendida {} días por {} infracciones de contenido.", usuarioId, dias, infracciones);
        if (avisos != null) {
            avisos.despuesDelPush(usuarioId, "CUENTA", com.adbrand.core.notificacion.entity.TipoNotificacion.SISTEMA,
                    "Tu cuenta fue suspendida por " + dias + " días", motivo, "inicio", true, 0);
        }
    }

    // Cada 10 minutos se reactivan las cuentas cuya suspensión automática ya terminó.
    @Scheduled(fixedDelay = 600_000, initialDelay = 60_000)
    public void reactivarVencidas() {
        List<Long> cuentas = jdbc.queryForList("""
                SELECT id FROM usuario WHERE estado = 'INACTIVO' AND suspendida_hasta IS NOT NULL AND suspendida_hasta <= ?""",
                Long.class, OffsetDateTime.now(reloj));
        int reactivadas = 0;
        for (Long cuenta : cuentas) {
            reactivadas += jdbc.update("""
                    UPDATE usuario SET estado = 'ACTIVO', motivo_suspension = NULL, fecha_suspension = NULL, suspendida_hasta = NULL
                    WHERE id = ?""", cuenta);
            // La empresa se entera por correo (y en la campanita) de que ya puede volver a entrar.
            if (avisos != null) {
                avisos.avisar(cuenta, "CUENTA", com.adbrand.core.notificacion.entity.TipoNotificacion.SISTEMA,
                        "Tu cuenta ya está activa", "Terminó la suspensión. Ya puedes volver a entrar y crear tus anuncios.",
                        "inicio", true, null);
            }
        }
        if (reactivadas > 0) {
            log.info("Se reactivaron {} cuentas al terminar su suspensión automática.", reactivadas);
        }
    }

    private static String recortar(String texto, int maximo) {
        if (texto == null) {
            return "";
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
