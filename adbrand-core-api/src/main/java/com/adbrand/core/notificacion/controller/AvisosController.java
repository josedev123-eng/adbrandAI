package com.adbrand.core.notificacion.controller;

import com.adbrand.core.notificacion.service.AvisosUsuario;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// La campanita 🔔 de la web: los últimos avisos de la empresa y cuántos no ha leído.
@RestController
@RequestMapping("/api/avisos")
public class AvisosController {

    private final AvisosUsuario avisos;

    public AvisosController(AvisosUsuario avisos) {
        this.avisos = avisos;
    }

    // { sinLeer, avisos: [{ id, tipo, titulo, cuerpo, pantalla, leido, fecha }] }
    @GetMapping
    public AvisosUsuario.Bandeja bandeja(@RequestAttribute("usuarioId") Long usuarioId) {
        return avisos.bandeja(usuarioId);
    }

    @PostMapping("/{id}/leido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leido(@RequestAttribute("usuarioId") Long usuarioId, @PathVariable Long id) {
        avisos.marcarLeido(usuarioId, id);
    }

    @PostMapping("/leidos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void todosLeidos(@RequestAttribute("usuarioId") Long usuarioId) {
        avisos.marcarTodos(usuarioId);
    }
}
