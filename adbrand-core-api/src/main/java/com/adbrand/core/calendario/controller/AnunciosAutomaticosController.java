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
