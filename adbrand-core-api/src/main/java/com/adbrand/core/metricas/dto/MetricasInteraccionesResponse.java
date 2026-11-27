package com.adbrand.core.metricas.dto;

import java.util.List;

// Interacciones del periodo: el total, cuántas de cada tipo y los anuncios con más interacciones.
public record MetricasInteraccionesResponse(
        long total,
        long clicsWhatsapp,
        long copiados,
        long compartidos,
        long descargas,
        List<AnuncioConInteracciones> destacados) {

    public record AnuncioConInteracciones(Long contenidoId, String titulo, long clicsWhatsapp, long total) {
    }
}
