package com.adbrand.core.calendario.controller;

import com.adbrand.core.calendario.service.AnunciosAutomaticosService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// HU 34 y 35: anuncios automáticos del calendario (festivos y eventos propios).
@RestController
@RequestMapping("/api/anuncios-automaticos")
public class AnunciosAutomaticosController {

    public record GuardarRequest(boolean activo, List<String> festivosExcluidos) {
    }

    public record SimulacionResponse(int creados) {
    }

    // "fotos": hasta 3 (la primera es la principal). "foto" se mantiene por la app móvil y las versiones anteriores.
    public record ProductoRequest(String descripcion, String foto, List<String> fotos) {
    }

    public record CerrarAvisoRequest(String aviso) {
    }

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final AnunciosAutomaticosService servicio;
    private final boolean simulacion;

    public AnunciosAutomaticosController(AnunciosAutomaticosService servicio,
                                         @Value("${anuncios-auto.simulacion:true}") boolean simulacion) {
        this.servicio = servicio;
        this.simulacion = simulacion;
    }

    @GetMapping
    public AnunciosAutomaticosService.Preferencia ver(@RequestAttribute("usuarioId") Long usuarioId) {
        return servicio.preferencia(usuarioId, LocalDate.now(LIMA));
    }

    @PutMapping
    public AnunciosAutomaticosService.Preferencia guardar(@RequestAttribute("usuarioId") Long usuarioId,
                                                          @RequestBody GuardarRequest datos) {
        return servicio.guardar(usuarioId, datos.activo(), datos.festivosExcluidos(), LocalDate.now(LIMA));
    }

    // Para descubrir la función: la tarjeta "Nuevo" y el aviso antes de una fecha grande (solo si está apagada).
    @GetMapping("/sugerencia")
    public AnunciosAutomaticosService.Sugerencia sugerencia(@RequestAttribute("usuarioId") Long usuarioId) {
        return servicio.sugerencia(usuarioId, LocalDate.now(LIMA));
    }

    @PostMapping("/avisos-cerrados")
    public void cerrarAviso(@RequestAttribute("usuarioId") Long usuarioId, @RequestBody CerrarAvisoRequest datos) {
        servicio.cerrarAviso(usuarioId, datos.aviso());
    }

    // El producto a promocionar en una fecha ("clave": código del festivo, o CAMPANA_<id> para un evento propio).
    @PutMapping("/productos/{clave}")
    public AnunciosAutomaticosService.Preferencia guardarProducto(@RequestAttribute("usuarioId") Long usuarioId,
                                                                  @org.springframework.web.bind.annotation.PathVariable String clave,
                                                                  @RequestBody ProductoRequest datos) {
        List<String> fotos = datos.fotos() != null ? datos.fotos()
                : datos.foto() == null ? List.of() : List.of(datos.foto());
        return servicio.guardarProducto(usuarioId, clave, datos.descripcion(), fotos, LocalDate.now(LIMA));
    }

    // { activo }: marca o desmarca el anuncio sugerido de un evento propio.
    public record EventoRequest(boolean activo) {
    }

    @PutMapping("/eventos/{campanaId}")
    public AnunciosAutomaticosService.Preferencia marcarEvento(@RequestAttribute("usuarioId") Long usuarioId,
                                                               @org.springframework.web.bind.annotation.PathVariable Long campanaId,
                                                               @RequestBody EventoRequest datos) {
        return servicio.marcarEvento(usuarioId, campanaId, datos.activo(), LocalDate.now(LIMA));
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/productos/{clave}")
    public AnunciosAutomaticosService.Preferencia quitarProducto(@RequestAttribute("usuarioId") Long usuarioId,
                                                                 @org.springframework.web.bind.annotation.PathVariable String clave) {
        return servicio.quitarProducto(usuarioId, clave, LocalDate.now(LIMA));
    }

    // Demo: crea ya los anuncios como si hoy fuera "fecha" (por defecto, hoy). Se apaga con ANUNCIOS_AUTO_SIMULACION=false.
    @PostMapping("/simular")
    public SimulacionResponse simular(@RequestAttribute("usuarioId") Long usuarioId,
                                      @RequestParam(required = false) LocalDate fecha) {
        if (!simulacion) {
            throw new com.adbrand.core.shared.error.AccesoDenegadoException("SIMULACION_APAGADA",
                    "La simulación de fechas está apagada en este servidor.");
        }
        return new SimulacionResponse(servicio.simular(usuarioId, fecha == null ? LocalDate.now(LIMA) : fecha));
    }
}
