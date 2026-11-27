package com.adbrand.core.ia.service;

import com.adbrand.core.ia.dto.ConsumoMesResponse;
import com.adbrand.core.notificacion.service.ServicioCorreo;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

// HU 19: avisa a los administradores (SUPERADMIN y TECNICO activos) cuando una empresa llega al porcentaje de aviso
// de su cupo mensual de tokens o lo agota, sin que tengan que abrir el panel. Se revisa después de cada consumo.
// Una sola alerta por empresa, por mes y por tipo (restricción única de la V80): no llena de correos.
@Service
public class AlertasCupoIa {

    // Notificaciones (campanita, push y correo). Opcional para las pruebas que arman el servicio a mano.
    private com.adbrand.core.notificacion.service.AvisosUsuario avisos;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAvisos(com.adbrand.core.notificacion.service.AvisosUsuario avisos) {
        this.avisos = avisos;
    }


    private static final Logger log = LoggerFactory.getLogger(AlertasCupoIa.class);
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    static final String AVISO = "CUPO_AVISO";
    static final String AGOTADO = "CUPO_AGOTADO";

    private final LimiteConsumoIa limites;
    private final JdbcTemplate jdbc;
    private final ServicioCorreo correo;

    public AlertasCupoIa(LimiteConsumoIa limites, JdbcTemplate jdbc, ServicioCorreo correo) {
        this.limites = limites;
        this.jdbc = jdbc;
        this.correo = correo;
    }

    // Nunca rompe la generación: si algo falla, solo queda en el log.
    public void revisar(Long usuarioId) {
        try {
            ConsumoMesResponse consumo = limites.consumoDelMes(usuarioId);
            if (consumo.limite() <= 0 || !consumo.enAlerta()) {
                return;
            }
            String empresa = nombreEmpresa(usuarioId);
            NumberFormat miles = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-PE"));
            String mensaje = consumo.agotado()
                    ? "La empresa %s agotó sus tokens de IA de este mes (%s de %s). No podrá generar textos hasta el día 1 o hasta mejorar su plan."
                            .formatted(empresa, miles.format(consumo.tokensUsados()), miles.format(consumo.limite()))
                    : "La empresa %s usó el %d %% de sus tokens de IA este mes (%s de %s)."
                            .formatted(empresa, consumo.porcentaje(), miles.format(consumo.tokensUsados()),
                                    miles.format(consumo.limite()));
            String tipo = consumo.agotado() ? AGOTADO : AVISO;
            if (registrar(tipo, usuarioId, YearMonth.now(LIMA).toString(), mensaje)) {
                avisarALaEmpresa(usuarioId, consumo.agotado(), consumo.porcentaje());
                avisarPorCorreo(consumo.agotado() ? "Una empresa agotó sus tokens de IA" : "Una empresa llegó al aviso de tokens de IA",
                        mensaje);
            }
        } catch (RuntimeException ex) {
            log.warn("No se pudo revisar la alerta de cupo de la empresa {}: {}", usuarioId, ex.getMessage());
        }
    }

    // La empresa también se entera (campanita, celular y correo), una sola vez por mes y por tramo.
    private void avisarALaEmpresa(Long usuarioId, boolean agotado, int porcentaje) {
        if (avisos == null) {
            return;
        }
        String titulo = agotado ? "Usaste todos tus tokens de IA del mes" : "Ya usaste el " + porcentaje + " % de tus tokens de IA";
        String cuerpo = agotado
                ? "No podrás crear anuncios con IA hasta el día 1. Si lo necesitas antes, mejora tu plan."
                : "Te queda poco para este mes. Si vas a crear más anuncios, revisa los planes.";
        avisos.avisar(usuarioId, "TOKENS", com.adbrand.core.notificacion.entity.TipoNotificacion.SISTEMA, titulo, cuerpo,
                "planes", true, null);
    }

    // true si la alerta es nueva; false si ya existía este mes (no se repite).
    boolean registrar(String tipo, Long usuarioId, String periodo, String mensaje) {
        int filas = jdbc.update("""
                INSERT INTO alerta_admin (tipo, usuario_id, periodo, mensaje) VALUES (?, ?, ?, ?)
                ON CONFLICT (tipo, usuario_id, periodo) DO NOTHING""", tipo, usuarioId, periodo,
                mensaje.length() > 300 ? mensaje.substring(0, 300) : mensaje);
        return filas > 0;
    }

    private String nombreEmpresa(Long usuarioId) {
        List<String> nombres = jdbc.queryForList("SELECT nombre_empresa FROM usuario WHERE id = ?", String.class, usuarioId);
        return nombres.isEmpty() ? "#" + usuarioId : nombres.get(0);
    }

    private void avisarPorCorreo(String asunto, String mensaje) {
        List<String> correos = jdbc.queryForList("""
                SELECT ua.correo FROM usuario_admin ua JOIN rol r ON r.id = ua.rol_id
                WHERE r.nombre IN ('SUPERADMIN', 'TECNICO') AND ua.estado = 'ACTIVO'""", String.class);
        for (String destino : correos) {
            correo.enviar(destino, "AdBrand.AI: " + asunto, mensaje + "\n\nRevísalo en el panel de administración → Consumo de IA.");
        }
    }
}
