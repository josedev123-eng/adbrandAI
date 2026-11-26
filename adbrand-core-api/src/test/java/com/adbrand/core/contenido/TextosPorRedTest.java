package com.adbrand.core.contenido;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.contenido.dto.PublicacionResponse;
import com.adbrand.core.contenido.dto.RedSocial;
import com.adbrand.core.contenido.entity.Contenido;
import com.adbrand.core.contenido.repository.ContenidoRepository;
import com.adbrand.core.contenido.service.MarcaDelNegocio;
import com.adbrand.core.contenido.service.PlantillaPromptAnuncio;
import com.adbrand.core.contenido.service.PublicacionService;
import com.adbrand.core.contenido.service.TextosPorRed;
import com.adbrand.core.ia.dto.ConsumoMesResponse;
import com.adbrand.core.ia.service.JsonDeIa;
import com.adbrand.core.ia.service.LimiteConsumoIa;
import com.adbrand.core.negocio.dto.PerfilNegocioResponse;
import com.adbrand.core.negocio.entity.Tono;
import com.adbrand.core.negocio.repository.PerfilNegocioRepository;
import java.awt.Color;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

// HU 10 (anuncio por red, V79): en la misma llamada la IA escribe el anuncio para las otras redes, y en
// "Listo para publicar" se cambia de red sin volver a llamar a la IA.
class TextosPorRedTest {

    @Test
    void laIaRecibeLasReglasDeLasOtrasRedesYSuFormaEnElJson() {
        PerfilNegocioResponse perfil = new PerfilNegocioResponse(1L, "Café Aroma", "Cafetería", "Oficinistas",
                Tono.CERCANO, "Café", null);

        String sistema = new PlantillaPromptAnuncio()
                .construirOpciones(perfil, "20% en cafés", RedSocial.INSTAGRAM, null, 4).sistema();

        assertThat(sistema).contains("\"otrasRedes\"")
                .contains("- FACEBOOK: máximo 120 palabras y 2 hashtags")
                .contains("- WHATSAPP: máximo 45 palabras y 1 hashtag ")
                .doesNotContain("- INSTAGRAM: máximo");
    }

    @Test
    void seLeenLasVersionesDeLasOtrasRedes() {
        var lista = JsonDeIa.listaDeObjetos("""
                {"opciones": [{"texto": "Para Instagram", "otrasRedes": {"FACEBOOK": "Para Facebook", "WHATSAPP": " "}}]}""",
                "opciones", "texto", "escena");

        assertThat(lista.get(0).otrasRedes()).containsExactly(Map.entry("FACEBOOK", "Para Facebook"));
        assertThat(TextosPorRed.leer(TextosPorRed.aJson(lista.get(0).otrasRedes())))
                .containsEntry(RedSocial.FACEBOOK, "Para Facebook");
        assertThat(TextosPorRed.leer("no es json")).isEmpty();
    }

    @Test
    void listoParaPublicarCambiaDeRedSinIaYSiNoHayVersionUsaLaPrincipal() {
        ContenidoRepository contenidos = mock(ContenidoRepository.class);
        MarcaDelNegocio marcas = mock(MarcaDelNegocio.class);
        LimiteConsumoIa limites = mock(LimiteConsumoIa.class);
        Contenido contenido = new Contenido();
        ReflectionTestUtils.setField(contenido, "id", 9L);
        contenido.setUsuarioId(7L);
        contenido.setRedSocial(RedSocial.INSTAGRAM);
        contenido.setOferta("20% en cafés");
        contenido.setTexto("Texto de Instagram #Cafe");
        contenido.setTextosRed(TextosPorRed.aJson(Map.of("FACEBOOK", "Texto más largo de Facebook #Cafe")));
        when(contenidos.findById(9L)).thenReturn(Optional.of(contenido));
        when(marcas.de(7L)).thenReturn(new MarcaDelNegocio.Marca("Café Aroma", null, null, null, Color.BLACK, Color.WHITE));
        when(limites.consumoDelMes(any())).thenReturn(new ConsumoMesResponse(0, 1, 0, "PLAN", "Pro", false, false));
        PublicacionService servicio = new PublicacionService(contenidos, mock(PerfilNegocioRepository.class),
                mock(UsuarioRepository.class), marcas, limites);

        PublicacionResponse facebook = servicio.preparar(7L, 9L, RedSocial.FACEBOOK);
        assertThat(facebook.textoParaPublicar()).startsWith("Texto más largo de Facebook");
        assertThat(facebook.red()).isEqualTo("FACEBOOK");
        assertThat(facebook.redes()).containsExactly("INSTAGRAM", "FACEBOOK");

        PublicacionResponse whatsapp = servicio.preparar(7L, 9L, RedSocial.WHATSAPP);
        assertThat(whatsapp.textoParaPublicar()).startsWith("Texto de Instagram");
        assertThat(whatsapp.red()).isEqualTo("INSTAGRAM");
    }

    // Si el modelo escribe algo antes o después del JSON, igual se leen las opciones (no se piden de una en una).
    @Test
    void seLeeElJsonAunqueVengaConTextoAlrededor() {
        var lista = JsonDeIa.listaDeObjetos(
                "Claro, aquí tienes tus opciones:\n{\"opciones\": [{\"texto\": \"Uno\"}, {\"texto\": \"Dos\"}]}\n¡Éxitos!",
                "opciones", "texto", "escena");

        assertThat(lista).extracting(JsonDeIa.TextoConExtra::texto).containsExactly("Uno", "Dos");
    }
}
