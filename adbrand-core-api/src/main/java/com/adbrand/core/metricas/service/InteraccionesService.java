package com.adbrand.core.metricas.service;

import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.contenido.service.PublicacionService;
import com.adbrand.core.metricas.dto.MetricasInteraccionesResponse;
import com.adbrand.core.metricas.dto.MetricasInteraccionesResponse.AnuncioConInteracciones;
import com.adbrand.core.shared.error.SolicitudInvalidaException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Interacciones de los anuncios (V88). El clic en "Pide por WhatsApp" llega al enlace público de AdBrand, se cuenta
// y se abre WhatsApp con el mensaje ya escrito. Copiar, compartir y descargar los avisa la web o la app.
@Service
public class InteraccionesService {

    public static final Set<String> TIPOS_DEL_DUENO = Set.of("COPIADO", "COMPARTIDO", "DESCARGA");
    private static final Set<String> REDES = Set.of("INSTAGRAM", "FACEBOOK", "WHATSAPP");

    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;

    public InteraccionesService(JdbcTemplate jdbc, UsuarioRepository usuarios) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
    }

    // El dueño copió, compartió o descargó su anuncio.
    @Transactional
    public void registrar(Long usuarioId, Long contenidoId, String tipo, String red) {
        if (tipo == null || !TIPOS_DEL_DUENO.contains(tipo)) {
            throw new SolicitudInvalidaException("TIPO_INVALIDO", "Ese tipo de interacción no existe.");
        }
        int filas = jdbc.update("""
                INSERT INTO interaccion_anuncio (usuario_id, contenido_id, tipo, red)
                SELECT usuario_id, id, ?, ? FROM contenido WHERE id = ? AND usuario_id = ?""",
                tipo, redValida(red), contenidoId, usuarioId);
        if (filas == 0) {
            throw new SolicitudInvalidaException("ANUNCIO_NO_ENCONTRADO", "Ese anuncio no existe.");
        }
    }

    // Alguien tocó el enlace de WhatsApp del anuncio: se cuenta y se devuelve a dónde ir (wa.me con el mensaje).
    @Transactional
    public Optional<String> clicWhatsapp(Long contenidoId, String red) {
        List<Map<String, Object>> filas = jdbc.queryForList(
                "SELECT usuario_id, oferta FROM contenido WHERE id = ? AND NOT eliminado", contenidoId);
        if (filas.isEmpty()) {
            return Optional.empty();
        }
        Long usuarioId = ((Number) filas.get(0).get("usuario_id")).longValue();
        String oferta = (String) filas.get(0).get("oferta");
        var usuario = usuarios.findById(usuarioId).orElse(null);
        String telefono = usuario == null ? null : PublicacionService.celularWhatsapp(usuario.getTelefono());
        if (telefono == null) {
            return Optional.empty();
        }
        jdbc.update("INSERT INTO interaccion_anuncio (usuario_id, contenido_id, tipo, red) VALUES (?, ?, 'CLIC_WHATSAPP', ?)",
                usuarioId, contenidoId, redValida(red));
        String nombre = usuario.getNombreEmpresa() == null ? "" : usuario.getNombreEmpresa();
        String mensaje = "Hola %s, vi su anuncio y quiero: %s".formatted(nombre, oferta).trim();
        return Optional.of("https://wa.me/" + telefono + "?text="
                + URLEncoder.encode(mensaje, StandardCharsets.UTF_8).replace("+", "%20"));
    }

    // Resumen del periodo (desde y hasta opcionales, AAAA-MM-DD, incluidos).
    @Transactional(readOnly = true)
    public MetricasInteraccionesResponse resumen(Long usuarioId, String desde, String hasta) {
        LocalDate inicio = fecha(desde, LocalDate.of(2000, 1, 1));
        LocalDate fin = fecha(hasta, LocalDate.of(2999, 12, 31)).plusDays(1);
        Map<String, Long> porTipo = new java.util.HashMap<>();
        jdbc.query("""
                SELECT tipo, count(*) AS total FROM interaccion_anuncio
                WHERE usuario_id = ? AND fecha >= ? AND fecha < ? GROUP BY tipo""",
                fila -> {
                    porTipo.put(fila.getString("tipo"), fila.getLong("total"));
                }, usuarioId, inicio.atStartOfDay(), fin.atStartOfDay());
        List<AnuncioConInteracciones> destacados = jdbc.query("""
                SELECT c.id, coalesce(nullif(c.titular, ''), c.oferta) AS titulo,
                       count(*) FILTER (WHERE i.tipo = 'CLIC_WHATSAPP') AS clics, count(*) AS total
                FROM interaccion_anuncio i JOIN contenido c ON c.id = i.contenido_id
                WHERE i.usuario_id = ? AND i.fecha >= ? AND i.fecha < ?
                GROUP BY c.id, titulo ORDER BY total DESC, c.id DESC LIMIT 5""",
                (fila, n) -> new AnuncioConInteracciones(fila.getLong("id"), recortar(fila.getString("titulo")),
                        fila.getLong("clics"), fila.getLong("total")),
                usuarioId, inicio.atStartOfDay(), fin.atStartOfDay());
        long clics = porTipo.getOrDefault("CLIC_WHATSAPP", 0L);
        long copiados = porTipo.getOrDefault("COPIADO", 0L);
        long compartidos = porTipo.getOrDefault("COMPARTIDO", 0L);
        long descargas = porTipo.getOrDefault("DESCARGA", 0L);
        return new MetricasInteraccionesResponse(clics + copiados + compartidos + descargas, clics, copiados,
                compartidos, descargas, destacados);
    }

    private static String redValida(String red) {
        return red != null && REDES.contains(red.toUpperCase()) ? red.toUpperCase() : null;
    }

    private static LocalDate fecha(String texto, LocalDate porDefecto) {
        if (texto == null || texto.isBlank()) {
            return porDefecto;
        }
        try {
            return LocalDate.parse(texto);
        } catch (java.time.format.DateTimeParseException ex) {
            throw new SolicitudInvalidaException("FECHA_INVALIDA", "Usa fechas con el formato AAAA-MM-DD.");
        }
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.length() <= 60 ? texto : texto.substring(0, 60) + "…";
    }
}
