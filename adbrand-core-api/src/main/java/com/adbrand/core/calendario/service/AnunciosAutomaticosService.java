package com.adbrand.core.calendario.service;

import com.adbrand.core.calendario.entity.Campana;
import com.adbrand.core.calendario.repository.CampanaRepository;
import com.adbrand.core.contenido.dto.GenerarAnuncioRequest;
import com.adbrand.core.contenido.dto.OpcionElegidaResponse;
import com.adbrand.core.contenido.dto.OpcionesAnuncioResponse;
import com.adbrand.core.contenido.dto.RedSocial;
import com.adbrand.core.contenido.service.OpcionesAnuncioService;
import com.adbrand.core.ia.service.LimiteConsumoIa;
import com.adbrand.core.notificacion.entity.TipoNotificacion;
import com.adbrand.core.notificacion.service.ServicioNotificaciones;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

// HU 34 y 35 (calendario): anuncios automáticos para los festivos y los eventos propios marcados.
// - El dueño los enciende (apagados por defecto). Al encenderlos, todos los festivos quedan activos y desmarca los
//   que no quiera. Sus eventos propios vienen desmarcados hasta que marque la casilla.
// - DIAS_ANTES antes de cada fecha, la IA crea las 4 opciones con el kit activo (como "Crear anuncio"), se elige la
//   primera como anuncio y se avisa al dueño para que lo revise, lo apruebe y lo programe. Nunca se publica solo.
// - Respeta el cupo de tokens del plan y no se repite: uno por cuenta, motivo y fecha (anuncio_sugerido, V81).
@Service
public class AnunciosAutomaticosService {

    private static final Logger log = LoggerFactory.getLogger(AnunciosAutomaticosService.class);
    public static final int DIAS_ANTES = 5;
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");

    public record Festivo(String codigo, String nombre, LocalDate fecha, boolean activo) {
    }

    public record Preferencia(boolean activo, List<Festivo> festivos, List<Sugerido> listos) {
    }

    public record Sugerido(Long id, String nombre, LocalDate fecha, Long contenidoId) {
    }

    private record Pendiente(Long usuarioId, String origen, String clave, String nombre, LocalDate fecha, String idea) {
    }

    private final JdbcTemplate jdbc;
    private final CampanaRepository campanas;
    private final OpcionesAnuncioService opciones;
    private final LimiteConsumoIa limites;
    private final ServicioNotificaciones notificaciones;

    public AnunciosAutomaticosService(JdbcTemplate jdbc, CampanaRepository campanas, OpcionesAnuncioService opciones,
                                      LimiteConsumoIa limites, ServicioNotificaciones notificaciones) {
        this.jdbc = jdbc;
        this.campanas = campanas;
        this.opciones = opciones;
        this.limites = limites;
        this.notificaciones = notificaciones;
    }

    // "Navidad" → "NAVIDAD"; "Día de la Madre" → "DIA_DE_LA_MADRE".
    public static String codigoDe(String nombre) {
        String sin = Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sin.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
    }

    // Lo que ve el dueño: si está encendido, los festivos de los próximos 12 meses (con su casilla) y los anuncios
    // automáticos ya listos de las últimas 2 semanas.
    public Preferencia preferencia(Long usuarioId, LocalDate hoy) {
        boolean activo = activo(usuarioId);
        Set<String> excluidos = excluidos(usuarioId);
        List<Festivo> festivos = proximosFestivos(hoy).stream()
                .map(f -> new Festivo(codigoDe(f.nombre()), f.nombre(), f.fecha(), !excluidos.contains(codigoDe(f.nombre()))))
                .toList();
        List<Sugerido> listos = jdbc.query("""
                SELECT id, nombre, fecha, contenido_id FROM anuncio_sugerido
                WHERE usuario_id = ? AND estado = 'LISTO' AND fecha_creacion >= now() - interval '14 days'
                ORDER BY fecha_creacion DESC""",
                (rs, i) -> new Sugerido(rs.getLong("id"), rs.getString("nombre"), rs.getDate("fecha").toLocalDate(),
                        rs.getObject("contenido_id") == null ? null : rs.getLong("contenido_id")),
                usuarioId);
        return new Preferencia(activo, festivos, listos);
    }

    // Encender o apagar, y los festivos que no quiere (códigos).
    public Preferencia guardar(Long usuarioId, boolean activo, List<String> festivosExcluidos, LocalDate hoy) {
        String excluidos = String.join(",", festivosExcluidos == null ? List.of()
                : festivosExcluidos.stream().map(String::trim).filter(c -> c.matches("[A-Z0-9_]{1,60}")).distinct().toList());
        jdbc.update("""
                INSERT INTO preferencia_anuncio_auto (usuario_id, activo, festivos_excluidos, actualizado_en)
                VALUES (?, ?, ?, now())
                ON CONFLICT (usuario_id) DO UPDATE
                SET activo = EXCLUDED.activo, festivos_excluidos = EXCLUDED.festivos_excluidos, actualizado_en = now()""",
                usuarioId, activo, excluidos);
        return preferencia(usuarioId, hoy);
    }

    // El programador diario: crea los anuncios de las fechas que caen dentro de los próximos DIAS_ANTES días.
    // "maximo" limita cuántos se crean por corrida (la IA de imágenes gratis tiene un tope diario).
    public int generarPendientes(LocalDate hoy, int maximo) {
        return generar(pendientes(hoy, null), maximo);
    }

    // Para la demo: genera ya, solo para esta cuenta, como si hoy fuera "hoy" (sin esperar al festivo).
    public int simular(Long usuarioId, LocalDate hoy) {
        return generar(pendientes(hoy, usuarioId), 10);
    }

    private int generar(List<Pendiente> lista, int maximo) {
        int creados = 0;
        for (Pendiente p : lista) {
            if (creados >= maximo) {
                log.info("Anuncios automáticos: se llegó al máximo de {} por corrida; el resto sigue mañana.", maximo);
                break;
            }
            if (crear(p)) {
                creados++;
            }
        }
        return creados;
    }

    private List<Pendiente> pendientes(LocalDate hoy, Long soloUsuario) {
        LocalDate hasta = hoy.plusDays(DIAS_ANTES);
        List<Pendiente> lista = new ArrayList<>();
        // Festivos de las cuentas que lo encendieron.
        List<Map<String, Object>> cuentas = jdbc.queryForList("""
                SELECT p.usuario_id, p.festivos_excluidos, n.rubro FROM preferencia_anuncio_auto p
                LEFT JOIN perfil_negocio n ON n.usuario_id = p.usuario_id
                WHERE p.activo""" + (soloUsuario == null ? "" : " AND p.usuario_id = " + soloUsuario.longValue()));
        List<FechasPeruanas.FechaComercial> festivos = proximosFestivos(hoy).stream()
                .filter(f -> !f.fecha().isBefore(hoy.plusDays(1)) && !f.fecha().isAfter(hasta)).toList();
        for (Map<String, Object> cuenta : cuentas) {
            Long usuarioId = ((Number) cuenta.get("usuario_id")).longValue();
            Set<String> excluidos = separar((String) cuenta.get("festivos_excluidos"));
            String rubro = (String) cuenta.get("rubro");
            for (FechasPeruanas.FechaComercial f : festivos) {
                String codigo = codigoDe(f.nombre());
                if (!excluidos.contains(codigo)) {
                    lista.add(new Pendiente(usuarioId, "FESTIVO", codigo, f.nombre(), f.fecha(), f.ideaPara(rubro)));
                }
            }
        }
        // Eventos propios marcados que empiezan en la ventana.
        for (Campana c : campanas.findAll()) {
            boolean enVentana = !c.getFechaInicio().isBefore(hoy.plusDays(1)) && !c.getFechaInicio().isAfter(hasta);
            if (c.isAnuncioAuto() && enVentana && (soloUsuario == null || soloUsuario.equals(c.getUsuarioId()))) {
                lista.add(new Pendiente(c.getUsuarioId(), "CAMPANA", "CAMPANA_" + c.getId(), c.getNombre(),
                        c.getFechaInicio(), null));
            }
        }
        return lista;
    }

    // Crea un anuncio (si no existía) y avisa. true si se creó.
    private boolean crear(Pendiente p) {
        Integer ya = jdbc.queryForObject("SELECT count(*) FROM anuncio_sugerido WHERE usuario_id = ? AND clave = ? AND fecha = ?",
                Integer.class, p.usuarioId(), p.clave(), p.fecha());
        if (ya != null && ya > 0) {
            return false;
        }
        if (limites.consumoDelMes(p.usuarioId()).agotado()) {
            anotar(p, null, "ERROR", "Sin tokens disponibles este mes.");
            return false;
        }
        try {
            String pedido = p.idea() == null || p.idea().isBlank()
                    ? "Anuncio para " + p.nombre() + " (" + DIA.format(p.fecha()) + ")."
                    : "Anuncio para " + p.nombre() + " (" + DIA.format(p.fecha()) + "): " + p.idea();
            OpcionesAnuncioResponse generadas = opciones.generar(p.usuarioId(),
                    new GenerarAnuncioRequest(recortar(pedido, 300), RedSocial.INSTAGRAM, recortar(p.nombre(), 80)),
                    com.adbrand.core.ia.entity.OrigenConsumo.ANUNCIO_AUTOMATICO);
            OpcionElegidaResponse elegida = opciones.elegir(p.usuarioId(), generadas.opciones().get(0).id());
            Long contenidoId = elegida.anuncio().id();
            anotar(p, contenidoId, "LISTO", null);
            Map<String, String> datos = new LinkedHashMap<>();
            datos.put("type", TipoNotificacion.ANUNCIO_SUGERIDO.valor());
            datos.put("contenido_id", String.valueOf(contenidoId));
            notificaciones.enviarAUsuario(p.usuarioId(), "Tu anuncio para " + p.nombre() + " está listo",
                    "Revísalo, apruébalo y prográmalo para el " + DIA.format(p.fecha()) + ".", datos);
            return true;
        } catch (RuntimeException ex) {
            log.warn("No se pudo crear el anuncio automático de {} para la cuenta {}: {}", p.nombre(), p.usuarioId(),
                    ex.getMessage());
            anotar(p, null, "ERROR", recortar(String.valueOf(ex.getMessage()), 300));
            return false;
        }
    }

    private void anotar(Pendiente p, Long contenidoId, String estado, String error) {
        jdbc.update("""
                INSERT INTO anuncio_sugerido (usuario_id, origen, clave, nombre, fecha, contenido_id, estado, error)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (usuario_id, clave, fecha) DO NOTHING""",
                p.usuarioId(), p.origen(), p.clave(), recortar(p.nombre(), 120), p.fecha(), contenidoId, estado, error);
    }

    private boolean activo(Long usuarioId) {
        List<Boolean> fila = jdbc.queryForList("SELECT activo FROM preferencia_anuncio_auto WHERE usuario_id = ?",
                Boolean.class, usuarioId);
        return !fila.isEmpty() && Boolean.TRUE.equals(fila.get(0));
    }

    private Set<String> excluidos(Long usuarioId) {
        List<String> fila = jdbc.queryForList("SELECT festivos_excluidos FROM preferencia_anuncio_auto WHERE usuario_id = ?",
                String.class, usuarioId);
        return fila.isEmpty() ? Set.of() : separar(fila.get(0));
    }

    private static Set<String> separar(String texto) {
        return texto == null || texto.isBlank() ? Set.of()
                : new LinkedHashSet<>(Arrays.stream(texto.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
    }

    // Festivos de hoy en adelante, los próximos 12 meses (sin repetir el mismo festivo).
    static List<FechasPeruanas.FechaComercial> proximosFestivos(LocalDate hoy) {
        List<FechasPeruanas.FechaComercial> todas = new ArrayList<>(FechasPeruanas.delAnio(hoy.getYear()));
        todas.addAll(FechasPeruanas.delAnio(hoy.getYear() + 1));
        LocalDate hasta = hoy.plusMonths(12);
        Set<String> vistos = new LinkedHashSet<>();
        List<FechasPeruanas.FechaComercial> lista = new ArrayList<>();
        for (FechasPeruanas.FechaComercial f : todas) {
            if (!f.fecha().isBefore(hoy) && f.fecha().isBefore(hasta) && vistos.add(codigoDe(f.nombre()))) {
                lista.add(f);
            }
        }
        lista.sort((a, b) -> a.fecha().compareTo(b.fecha()));
        return lista;
    }

    private static String recortar(String texto, int maximo) {
        return texto == null || texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
