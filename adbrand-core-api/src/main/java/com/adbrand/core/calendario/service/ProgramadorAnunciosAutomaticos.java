package com.adbrand.core.calendario.service;

import java.time.LocalDate;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Cada madrugada crea los anuncios automáticos de los festivos y eventos que vienen (ver AnunciosAutomaticosService).
@Component
public class ProgramadorAnunciosAutomaticos {

    private static final Logger log = LoggerFactory.getLogger(ProgramadorAnunciosAutomaticos.class);

    private final AnunciosAutomaticosService servicio;
    private final ZoneId zona;
    private final int maximo;

    public ProgramadorAnunciosAutomaticos(AnunciosAutomaticosService servicio,
                                          @Value("${notificaciones.zona:America/Lima}") String zona,
                                          @Value("${anuncios-auto.maximo-por-dia:30}") int maximo) {
        this.servicio = servicio;
        this.zona = ZoneId.of(zona);
        this.maximo = maximo;
    }

    @Scheduled(cron = "${anuncios-auto.cron:0 0 6 * * *}", zone = "${notificaciones.zona:America/Lima}")
    public void crearAnunciosDeLosProximosDias() {
        int creados = servicio.generarPendientes(LocalDate.now(zona), maximo);
        if (creados > 0) {
            log.info("Anuncios automáticos: {} creado(s).", creados);
        }
    }
}
