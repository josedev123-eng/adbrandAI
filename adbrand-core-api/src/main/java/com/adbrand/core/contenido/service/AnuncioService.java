package com.adbrand.core.contenido.service;

import com.adbrand.core.brandkit.repository.KitMarcaRepository;
import com.adbrand.core.contenido.dto.AnuncioGeneradoResponse;
import com.adbrand.core.contenido.dto.GenerarAnuncioRequest;
import com.adbrand.core.contenido.dto.IdentidadMarca;
import com.adbrand.core.contenido.dto.PromptAnuncio;
import com.adbrand.core.contenido.dto.RedSocial;
import com.adbrand.core.contenido.entity.Contenido;
import com.adbrand.core.contenido.entity.EstadoContenido;
import com.adbrand.core.contenido.repository.ContenidoRepository;
import com.adbrand.core.ia.entity.OrigenConsumo;
import com.adbrand.core.ia.service.ServicioIa;
import com.adbrand.core.negocio.dto.PerfilNegocioResponse;
import com.adbrand.core.negocio.service.PerfilNegocioService;
import com.adbrand.core.revision.dto.ResultadoRevision;
import com.adbrand.core.revision.service.FiltroContenido;
import com.adbrand.core.shared.error.RecursoNoEncontradoException;
import org.springframework.stereotype.Service;

// Junta las piezas de la HU 10 (perfil + plantilla + IA) y de la HU 13 (filtro + guardar con estado).
@Service
public class AnuncioService {

    private final PerfilNegocioService perfilService;
    private final PlantillaPromptAnuncio plantilla;
    private final ServicioIa ia;
    private final FiltroContenido filtro;
    private final ContenidoRepository contenidos;
    private final KitMarcaRepository kits;

    public AnuncioService(PerfilNegocioService perfilService, PlantillaPromptAnuncio plantilla, ServicioIa ia,
            FiltroContenido filtro, ContenidoRepository contenidos, KitMarcaRepository kits) {
        this.perfilService = perfilService;
        this.plantilla = plantilla;
        this.ia = ia;
        this.filtro = filtro;
        this.contenidos = contenidos;
        this.kits = kits;
    }

    // HU 31 y V77: la identidad del kit activo; null si el negocio aún no tiene kit.
    private IdentidadMarca identidadActual(Long usuarioId) {
        return kits.kitActivo(usuarioId)
                .map(IdentidadMarca::desde)
                .orElse(null);
    }

    public AnuncioGeneradoResponse generar(Long usuarioId, GenerarAnuncioRequest datos) {
        // HU 10, criterio 1: sin perfil registrado no se puede generar (responde 404 PERFIL_NO_ENCONTRADO).
        PerfilNegocioResponse perfil = perfilService.obtener(usuarioId);
        PromptAnuncio prompt = plantilla.construir(perfil, datos.oferta(), datos.redSocial(),
                identidadActual(usuarioId), datos.ocasion());
        // HU 17: los tokens usados se suman a la empresa que pidió el anuncio.
        String texto = ia.generarTexto(prompt.sistema(), prompt.usuario(), usuarioId, OrigenConsumo.ANUNCIO);
        return guardar(usuarioId, perfil, datos.oferta(), datos.redSocial(), texto, prompt, ia.esSimulado());
    }

    // HU 31: lo usan también las opciones de anuncio para armar el prompt con la voz del kit.
    public IdentidadMarca identidadDe(Long usuarioId) {
        return identidadActual(usuarioId);
    }

    // Pasa el texto por el filtro (HU 13) y lo guarda como contenido. Lo usa también "elegir una opción".
    public AnuncioGeneradoResponse guardar(Long usuarioId, PerfilNegocioResponse perfil, String oferta,
                                           RedSocial red, String texto, PromptAnuncio prompt, boolean simulado) {
        return guardar(usuarioId, perfil, oferta, red, texto, prompt, simulado, null);
    }

    // HU 67: con el titular corto de la opción elegida (null si no hay).
    public AnuncioGeneradoResponse guardar(Long usuarioId, PerfilNegocioResponse perfil, String oferta,
                                           RedSocial red, String texto, PromptAnuncio prompt, boolean simulado,
                                           String titular) {
        // HU 13, criterio 1: todo texto generado pasa por el filtro antes de poder usarse.
        ResultadoRevision revision = filtro.revisar(texto);

        Contenido contenido = new Contenido();
        contenido.setUsuarioId(usuarioId);
        contenido.setTipo(Contenido.TIPO_ANUNCIO);
        contenido.setRedSocial(red);
        contenido.setTono(perfil.tono());
        contenido.setOferta(oferta);
        contenido.setTexto(texto);
        contenido.setTitular(titular);
        // HU 13, criterio 2: si incumple alguna regla queda DUDOSO y no se publica.
        contenido.setEstado(revision.aprobado() ? EstadoContenido.APROBADO : EstadoContenido.DUDOSO);
        contenido.setMotivoRevision(recortar(revision.motivoTexto()));
        // HU 12: guardar el prompt original para permitir regeneración
        contenido.setPromptOriginal(prompt.sistema() + "\n\n---\n\n" + prompt.usuario());

        return AnuncioGeneradoResponse.desde(contenidos.save(contenido), simulado);
    }

    // HU 10 (V79): guarda en el anuncio la versión para las otras redes que vino con la opción elegida.
    public void ponerTextosRed(Long contenidoId, String textosRed) {
        if (contenidoId == null || textosRed == null) {
            return;
        }
        contenidos.findById(contenidoId).ifPresent(contenido -> {
            contenido.setTextosRed(textosRed);
            contenidos.save(contenido);
        });
    }

    // HU 12: regenera un contenido usando los mismos parámetros originales
    // El anuncio que ya se creó al elegir una opción (si sigue existiendo): volver a elegirla no crea otro igual.
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public java.util.Optional<AnuncioGeneradoResponse> existente(Long usuarioId, Long contenidoId, boolean simulado) {
        if (contenidoId == null) {
            return java.util.Optional.empty();
        }
        return contenidos.findById(contenidoId)
                .filter(c -> c.getUsuarioId().equals(usuarioId) && !c.isEliminado())
                .map(c -> AnuncioGeneradoResponse.desde(c, simulado));
    }

    public AnuncioGeneradoResponse regenerar(Long usuarioId, Long contenidoId) {
        // Obtener el contenido original
        Contenido original = contenidos.findById(contenidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("CONTENIDO_NO_ENCONTRADO", "Contenido no encontrado: " + contenidoId));

        if (!original.getUsuarioId().equals(usuarioId)) {
            throw new RecursoNoEncontradoException(
                    "CONTENIDO_NO_ENCONTRADO", "El contenido no existe o no es de tu empresa.");
        }

        // Obtener el perfil actual del usuario
        PerfilNegocioResponse perfil = perfilService.obtener(usuarioId);

        // Reutilizar los parámetros originales: redSocial, tono, oferta
        // Pero usar el perfil actual (puede haber cambiado el tono)
        PromptAnuncio prompt = plantilla.construir(perfil, original.getOferta(), original.getRedSocial(),
                identidadActual(usuarioId));
        String texto = ia.generarTexto(prompt.sistema(), prompt.usuario(), usuarioId, OrigenConsumo.REGENERAR_ANUNCIO);

        // Pasar por el filtro nuevamente
        ResultadoRevision revision = filtro.revisar(texto);

        Contenido nuevo = new Contenido();
        nuevo.setUsuarioId(usuarioId);
        nuevo.setTipo(Contenido.TIPO_ANUNCIO);
        nuevo.setRedSocial(original.getRedSocial());
        nuevo.setTono(perfil.tono()); // Usar el tono actual del perfil
        nuevo.setOferta(original.getOferta());
        nuevo.setTexto(texto);
        nuevo.setEstado(revision.aprobado() ? EstadoContenido.APROBADO : EstadoContenido.DUDOSO);
        nuevo.setMotivoRevision(recortar(revision.motivoTexto()));
        nuevo.setPromptOriginal(prompt.sistema() + "\n\n---\n\n" + prompt.usuario());

        return AnuncioGeneradoResponse.desde(contenidos.save(nuevo), ia.esSimulado());
    }

    // La columna motivo_revision acepta hasta 500 caracteres.
    private static String recortar(String motivo) {
        return motivo == null || motivo.length() <= 500 ? motivo : motivo.substring(0, 497) + "...";
    }
}