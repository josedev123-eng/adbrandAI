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

    // Notificaciones (campanita, push y correo). Opcional para las pruebas que arman el servicio a mano.
    private com.adbrand.core.notificacion.service.AvisosUsuario avisos;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAvisos(com.adbrand.core.notificacion.service.AvisosUsuario avisos) {
        this.avisos = avisos;
    }


    private static final Logger log = LoggerFactory.getLogger(AnunciosAutomaticosService.class);
    public static final int DIAS_ANTES = 5;
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");

    // "producto": lo que el dueño eligió promocionar en esa fecha (null si no eligió).
    public record Festivo(String codigo, String nombre, LocalDate fecha, boolean activo, Producto producto) {
    }

    // "fotos": cuántas fotos tiene (0 a 3).
    public record Producto(String descripcion, boolean conFoto, int fotos) {
    }

    public static final int MAXIMO_FOTOS = 3;

    // "eventos": todos los eventos propios que vienen; "activo" = su casilla de anuncio sugerido (y su producto).
    public record Preferencia(boolean activo, List<Festivo> festivos, List<Festivo> eventos, List<Sugerido> listos) {
    }

    public record Sugerido(Long id, String nombre, LocalDate fecha, Long contenidoId) {
    }

    private record Pendiente(Long usuarioId, String origen, String clave, String nombre, LocalDate fecha, String idea) {
    }

    private record ProductoGuardado(String descripcion, String foto, List<String> fotosExtra) {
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
        String rubro = rubroDe(usuarioId);
        Map<String, ProductoGuardado> productos = productos(usuarioId);
        List<Festivo> festivos = proximosFestivos(hoy).stream()
                .filter(f -> f.aplicaA(rubro))
                .map(f -> new Festivo(codigoDe(f.nombre()), f.nombre(), f.fecha(), !excluidos.contains(codigoDe(f.nombre())),
                        resumen(productos.get(codigoDe(f.nombre())))))
                .toList();
        List<Festivo> eventos = campanas.findAll().stream()
                .filter(c -> c.getUsuarioId().equals(usuarioId) && !c.getFechaInicio().isBefore(hoy))
                .sorted(java.util.Comparator.comparing(Campana::getFechaInicio))
                .map(c -> new Festivo("CAMPANA_" + c.getId(), c.getNombre(), c.getFechaInicio(), c.isAnuncioAuto(),
                        resumen(productos.get("CAMPANA_" + c.getId()))))
                .toList();
        List<Sugerido> listos = jdbc.query("""
                SELECT id, nombre, fecha, contenido_id FROM anuncio_sugerido
                WHERE usuario_id = ? AND estado = 'LISTO' AND fecha_creacion >= now() - interval '14 days'
                ORDER BY fecha_creacion DESC""",
                (rs, i) -> new Sugerido(rs.getLong("id"), rs.getString("nombre"), rs.getDate("fecha").toLocalDate(),
                        rs.getObject("contenido_id") == null ? null : rs.getLong("contenido_id")),
                usuarioId);
        return new Preferencia(activo, festivos, eventos, listos);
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

    // Para que el dueño descubra la función (solo si no la tiene encendida):
    // - "nuevo": la tarjeta "Nuevo: anuncios listos para tus fechas" en Inicio, hasta que la active o la cierre;
    // - "proximaFecha": el festivo de su rubro que llega en DIAS_AVISO días o menos ("🎁 Faltan 12 días para Navidad").
    public static final int DIAS_AVISO = 15;

    public record Sugerencia(boolean nuevo, Festivo proximaFecha) {
    }

    public Sugerencia sugerencia(Long usuarioId, LocalDate hoy) {
        if (activo(usuarioId)) {
            return new Sugerencia(false, null);
        }
        Set<String> cerrados = cerrados(usuarioId);
        String rubro = rubroDe(usuarioId);
        Festivo proxima = proximosFestivos(hoy).stream()
                .filter(f -> f.aplicaA(rubro))
                .filter(f -> !f.fecha().isAfter(hoy.plusDays(DIAS_AVISO)))
                .filter(f -> !cerrados.contains(codigoDe(f.nombre()) + "-" + f.fecha().getYear()))
                .findFirst()
                .map(f -> new Festivo(codigoDe(f.nombre()), f.nombre(), f.fecha(), false, null))
                .orElse(null);
        return new Sugerencia(!cerrados.contains("NUEVO"), proxima);
    }

    // "Ahora no" o la X: no se vuelve a mostrar ese aviso ("NUEVO" o "NAVIDAD-2026").
    public void cerrarAviso(Long usuarioId, String aviso) {
        if (aviso == null || !aviso.matches("[A-Z0-9_]{1,60}(-\\d{4})?")) {
            return;
        }
        Set<String> cerrados = new LinkedHashSet<>(cerrados(usuarioId));
        cerrados.add(aviso);
        jdbc.update("""
                INSERT INTO preferencia_anuncio_auto (usuario_id, avisos_cerrados, actualizado_en) VALUES (?, ?, now())
                ON CONFLICT (usuario_id) DO UPDATE SET avisos_cerrados = EXCLUDED.avisos_cerrados, actualizado_en = now()""",
                usuarioId, String.join(",", cerrados));
    }

    private Set<String> cerrados(Long usuarioId) {
        List<String> fila = jdbc.queryForList("SELECT avisos_cerrados FROM preferencia_anuncio_auto WHERE usuario_id = ?",
                String.class, usuarioId);
        return fila.isEmpty() ? Set.of() : separar(fila.get(0));
    }

    // El producto a promocionar en una fecha: foto opcional (data URL JPG o PNG) y una línea con el producto.
    public Preferencia guardarProducto(Long usuarioId, String clave, String descripcion, String foto, LocalDate hoy) {
        return guardarProducto(usuarioId, clave, descripcion, foto == null ? List.of() : List.of(foto), hoy);
    }

    // HU 35: hasta 3 fotos del producto (la primera es la principal).
    public Preferencia guardarProducto(Long usuarioId, String clave, String descripcion, List<String> fotos, LocalDate hoy) {
        if (clave == null || !clave.matches("[A-Z0-9_]{1,80}")) {
            throw new com.adbrand.core.shared.error.SolicitudInvalidaException("FECHA_INVALIDA", "Esa fecha no existe.");
        }
        String texto = descripcion == null ? "" : descripcion.trim();
        if (texto.isEmpty() || texto.length() > 150) {
            throw new com.adbrand.core.shared.error.SolicitudInvalidaException("PRODUCTO_INVALIDO",
                    "Escribe qué quieres promocionar (hasta 150 caracteres).");
        }
        List<String> limpias = (fotos == null ? List.<String>of() : fotos).stream()
                .filter(f -> f != null && !f.isBlank()).map(String::trim).toList();
        if (limpias.size() > MAXIMO_FOTOS) {
            throw new com.adbrand.core.shared.error.SolicitudInvalidaException("DEMASIADAS_FOTOS",
                    "Puedes subir hasta " + MAXIMO_FOTOS + " fotos por fecha.");
        }
        for (String f : limpias) {
            if (!f.matches("^data:image/(png|jpeg|jpg);base64,[A-Za-z0-9+/=\\s]+$") || f.length() > 8_000_000) {
                throw new com.adbrand.core.shared.error.SolicitudInvalidaException("FOTO_INVALIDA",
                        "Cada foto debe ser una imagen JPG o PNG de hasta 5 MB.");
            }
        }
        String fotoLimpia = limpias.isEmpty() ? null : limpias.get(0);
        String extra = limpias.size() > 1 ? jsonDe(limpias.subList(1, limpias.size())) : null;
        jdbc.update("""
                INSERT INTO producto_auto (usuario_id, clave, descripcion, foto, fotos_extra, actualizado_en)
                VALUES (?, ?, ?, ?, ?, now())
                ON CONFLICT (usuario_id, clave) DO UPDATE
                SET descripcion = EXCLUDED.descripcion, foto = EXCLUDED.foto, fotos_extra = EXCLUDED.fotos_extra,
                    actualizado_en = now()""",
                usuarioId, clave, texto, fotoLimpia, extra);
        return preferencia(usuarioId, hoy);
    }

    // Con "Prepárame los anuncios" encendido, al marcar un evento (al crearlo o después) aparece al instante en la
    // campanita: "Prepararemos un anuncio para tu {evento} el {fecha}". Apagado no se avisa (no se creará nada).
    public void avisarEventoMarcado(Long usuarioId, String nombre, LocalDate fecha, LocalDate hoy) {
        if (avisos == null || fecha == null || fecha.isBefore(hoy) || !activo(usuarioId)) {
            return;
        }
        LocalDate dia = fecha.minusDays(DIAS_ANTES);
        String titulo = "Prepararemos un anuncio para tu " + nombre + " el " + DIA.format(fecha);
        String cuerpo = !dia.isAfter(hoy)
                ? "Mañana a primera hora la IA lo creará y te avisaremos para que lo revises."
                : "El " + DIA.format(dia) + " (5 días antes) la IA lo creará y te avisaremos para que lo revises.";
        avisos.campanitaYPush(usuarioId, "ANUNCIO_SUGERIDO", TipoNotificacion.ANUNCIO_SUGERIDO, titulo, cuerpo, "calendario");
    }

    // La casilla de anuncio sugerido de un evento propio: se marca o desmarca cuando el dueño quiera.
    // Solo los eventos de esta empresa.
    public Preferencia marcarEvento(Long usuarioId, Long campanaId, boolean activo, LocalDate hoy) {
        campanas.findById(campanaId).filter(c -> c.getUsuarioId().equals(usuarioId)).ifPresent(c -> {
            boolean antes = c.isAnuncioAuto();
            c.setAnuncioAuto(activo);
            campanas.save(c);
            if (activo && !antes) {
                avisarEventoMarcado(usuarioId, c.getNombre(), c.getFechaInicio(), hoy);
            }
        });
        return preferencia(usuarioId, hoy);
    }

    public Preferencia quitarProducto(Long usuarioId, String clave, LocalDate hoy) {
        jdbc.update("DELETE FROM producto_auto WHERE usuario_id = ? AND clave = ?", usuarioId, clave);
        return preferencia(usuarioId, hoy);
    }

    private Map<String, ProductoGuardado> productos(Long usuarioId) {
        Map<String, ProductoGuardado> mapa = new LinkedHashMap<>();
        jdbc.query("SELECT clave, descripcion, foto, fotos_extra FROM producto_auto WHERE usuario_id = ?",
                rs -> {
                    mapa.put(rs.getString("clave"), new ProductoGuardado(rs.getString("descripcion"), rs.getString("foto"),
                            listaDe(rs.getString("fotos_extra"))));
                },
                usuarioId);
        return mapa;
    }

    private static Producto resumen(ProductoGuardado guardado) {
        if (guardado == null) {
            return null;
        }
        int cantidad = (guardado.foto() != null ? 1 : 0) + guardado.fotosExtra().size();
        return new Producto(guardado.descripcion(), guardado.foto() != null, cantidad);
    }

    private static final tools.jackson.databind.ObjectMapper JSON = new tools.jackson.databind.ObjectMapper();

    private static String jsonDe(List<String> lista) {
        return JSON.writeValueAsString(lista);
    }

    private static List<String> listaDe(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return List.of(JSON.readValue(json, String[].class));
        } catch (RuntimeException ex) {
            return List.of();
        }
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
        // Solo las cuentas con "Prepárame los anuncios" encendido: apagado, no se crea nada (ni festivos ni eventos).
        Set<Long> encendidas = new java.util.HashSet<>();
        for (Map<String, Object> cuenta : cuentas) {
            Long usuarioId = ((Number) cuenta.get("usuario_id")).longValue();
            encendidas.add(usuarioId);
            Set<String> excluidos = separar((String) cuenta.get("festivos_excluidos"));
            String rubro = (String) cuenta.get("rubro");
            for (FechasPeruanas.FechaComercial f : festivos) {
                String codigo = codigoDe(f.nombre());
                if (!excluidos.contains(codigo) && f.aplicaA(rubro)) {
                    lista.add(new Pendiente(usuarioId, "FESTIVO", codigo, f.nombre(), f.fecha(), f.ideaPara(rubro)));
                }
            }
        }
        // Eventos propios marcados que empiezan en la ventana (solo si la cuenta tiene el interruptor encendido).
        for (Campana c : campanas.findAll()) {
            boolean enVentana = !c.getFechaInicio().isBefore(hoy.plusDays(1)) && !c.getFechaInicio().isAfter(hasta);
            if (c.isAnuncioAuto() && enVentana && encendidas.contains(c.getUsuarioId())
                    && (soloUsuario == null || soloUsuario.equals(c.getUsuarioId()))) {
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
            // Si el dueño eligió producto para esta fecha, el anuncio es de su producto real (y su foto); si no, la
            // idea de la fecha según su rubro.
            ProductoGuardado producto = productos(p.usuarioId()).get(p.clave());
            String pedido;
            String foto = null;
            List<String> fotosExtra = null;
            if (producto != null) {
                pedido = producto.descripcion() + ". Anuncio para " + p.nombre() + " (" + DIA.format(p.fecha()) + ").";
                if (producto.foto() != null) {
                    foto = producto.foto();
                    fotosExtra = producto.fotosExtra().isEmpty() ? null : producto.fotosExtra();
                    pedido += " Pon el producto de la foto en un ambiente de " + p.nombre() + ".";
                }
            } else {
                pedido = p.idea() == null || p.idea().isBlank()
                        ? "Anuncio para " + p.nombre() + " (" + DIA.format(p.fecha()) + ")."
                        : "Anuncio para " + p.nombre() + " (" + DIA.format(p.fecha()) + "): " + p.idea();
            }
            OpcionesAnuncioResponse generadas = opciones.generar(p.usuarioId(),
                    new GenerarAnuncioRequest(recortar(pedido, 300), RedSocial.INSTAGRAM, recortar(p.nombre(), 80), foto,
                            fotosExtra),
                    com.adbrand.core.ia.entity.OrigenConsumo.ANUNCIO_AUTOMATICO);
            OpcionElegidaResponse elegida = opciones.elegir(p.usuarioId(), generadas.opciones().get(0).id());
            Long contenidoId = elegida.anuncio().id();
            anotar(p, contenidoId, "LISTO", null);
            Map<String, String> datos = new LinkedHashMap<>();
            datos.put("type", TipoNotificacion.ANUNCIO_SUGERIDO.valor());
            datos.put("contenido_id", String.valueOf(contenidoId));
            String titulo = "Tu anuncio para " + p.nombre() + " está listo";
            String cuerpo = "Revísalo, apruébalo y prográmalo para el " + DIA.format(p.fecha()) + ".";
            int enviados = notificaciones.enviarAUsuario(p.usuarioId(), titulo, cuerpo, datos);
            if (avisos != null) {
                avisos.despuesDelPush(p.usuarioId(), "ANUNCIO_SUGERIDO", TipoNotificacion.ANUNCIO_SUGERIDO, titulo, cuerpo,
                        "misAnuncios", false, enviados);
            }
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

    private String rubroDe(Long usuarioId) {
        List<String> fila = jdbc.queryForList("SELECT rubro FROM perfil_negocio WHERE usuario_id = ?", String.class, usuarioId);
        return fila.isEmpty() ? null : fila.get(0);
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
