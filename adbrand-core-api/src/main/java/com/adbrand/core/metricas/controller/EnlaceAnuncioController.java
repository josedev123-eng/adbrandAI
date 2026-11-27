package com.adbrand.core.metricas.controller;

import com.adbrand.core.metricas.service.InteraccionesService;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Enlace público "Pide por WhatsApp" de cada anuncio: /p/{id}?red=INSTAGRAM. No pide sesión (lo abre el cliente
// del negocio): cuenta el clic y lo lleva a WhatsApp con el mensaje ya escrito.
@RestController
public class EnlaceAnuncioController {

    private final InteraccionesService interacciones;

    public EnlaceAnuncioController(InteraccionesService interacciones) {
        this.interacciones = interacciones;
    }

    @GetMapping("/p/{contenidoId}")
    public ResponseEntity<Void> abrir(@PathVariable Long contenidoId, @RequestParam(required = false) String red) {
        return interacciones.clicWhatsapp(contenidoId, red)
                .map(destino -> ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, destino)
                        .<Void>build())
                .orElseGet(() -> ResponseEntity.status(HttpStatus.FOUND).location(URI.create("https://wa.me/")).build());
    }
}
