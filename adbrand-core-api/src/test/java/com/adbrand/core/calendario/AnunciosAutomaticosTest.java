package com.adbrand.core.calendario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.adbrand.core.auth.entity.Usuario;
import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.calendario.entity.Campana;
import com.adbrand.core.calendario.entity.TipoCampana;
import com.adbrand.core.calendario.repository.CampanaRepository;
import com.adbrand.core.calendario.service.AnunciosAutomaticosService;
import com.adbrand.core.contenido.dto.AnuncioGeneradoResponse;
import com.adbrand.core.contenido.dto.GenerarAnuncioRequest;
import com.adbrand.core.contenido.dto.OpcionAnuncioResponse;
import com.adbrand.core.contenido.dto.OpcionElegidaResponse;
import com.adbrand.core.contenido.dto.OpcionesAnuncioResponse;
import com.adbrand.core.contenido.dto.RedSocial;
import com.adbrand.core.contenido.service.OpcionesAnuncioService;
import com.adbrand.core.ia.dto.ConsumoMesResponse;
import com.adbrand.core.ia.entity.OrigenConsumo;
import com.adbrand.core.ia.service.LimiteConsumoIa;
import com.adbrand.core.notificacion.service.ServicioNotificaciones;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Anuncios automáticos (V81): apagados por defecto; al encenderlos, todos los festivos activos y el dueño desmarca;
// los eventos propios vienen desmarcados. 5 días antes se crea el anuncio con la IA (aquí simulada) y se avisa.
// Base local real; cada prueba se deshace al terminar.
@SpringBootTest
@Transactional
class AnunciosAutomaticosTest {

    // Cuatro días antes de Navidad: la ventana de 5 días la incluye.
    private static final LocalDate HOY = LocalDate.of(2026, 12, 21);

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private CampanaRepository campanas;

    private OpcionesAnuncioService opciones;
    private LimiteConsumoIa limites;
    private ServicioNotificaciones notificaciones;
    private AnunciosAutomaticosService servicio;
    private Long cuenta;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setNombreEmpresa("Cafetería Automática");
        usuario.setCorreo("auto.anuncios@adbrand.pe");
        usuario.setContrasenaHash("$2a$10$hashDePruebaQueNoSeUsaParaEntrar.............");
        cuenta = usuarios.saveAndFlush(usuario).getId();
        opciones = mock(OpcionesAnuncioService.class);
        limites = mock(LimiteConsumoIa.class);
        notificaciones = mock(ServicioNotificaciones.class);
        servicio = new AnunciosAutomaticosService(jdbc, campanas, opciones, limites, notificaciones);
        when(limites.consumoDelMes(anyLong())).thenReturn(new ConsumoMesResponse(0, 30000, 0, "PLAN", "Pro", false, false));
        OpcionAnuncioResponse opcion = new OpcionAnuncioResponse(70L, 1, "Foto", "Texto", "data:,", "cloudflare", false, false, false);
        when(opciones.generar(anyLong(), any(GenerarAnuncioRequest.class), eq(OrigenConsumo.ANUNCIO_AUTOMATICO)))
                .thenReturn(new OpcionesAnuncioResponse(5L, "oferta", RedSocial.INSTAGRAM, List.of(opcion)));
        when(opciones.elegir(anyLong(), eq(70L))).thenReturn(new OpcionElegidaResponse(
                new AnuncioGeneradoResponse(900L, "Texto", RedSocial.INSTAGRAM, null, false, null, null), opcion));
    }

    private int sugeridos(String estado) {
        return jdbc.queryForObject("SELECT count(*) FROM anuncio_sugerido WHERE usuario_id = ? AND estado = ?",
                Integer.class, cuenta, estado);
    }

    @Test
    void vieneApagadoYAlEncenderloTodosLosFestivosQuedanActivos() {
        var inicial = servicio.preferencia(cuenta, HOY);
        assertThat(inicial.activo()).isFalse();

        var encendido = servicio.guardar(cuenta, true, List.of(), HOY);
        assertThat(encendido.activo()).isTrue();
        assertThat(encendido.festivos()).isNotEmpty().allMatch(AnunciosAutomaticosService.Festivo::activo);

        var sinNavidad = servicio.guardar(cuenta, true, List.of("NAVIDAD"), HOY);
        assertThat(sinNavidad.festivos()).filteredOn(f -> f.codigo().equals("NAVIDAD"))
                .singleElement().matches(f -> !f.activo());
    }

    @Test
    void apagadoNoCreaNada() {
        assertThat(servicio.simular(cuenta, HOY)).isZero();
        verify(opciones, never()).generar(anyLong(), any(), any());
    }

    @Test
    void encendidoCreaElAnuncioDeNavidadUnaSolaVezYAvisa() {
        servicio.guardar(cuenta, true, List.of(), HOY);

        assertThat(servicio.simular(cuenta, HOY)).isPositive();
        int creados = sugeridos("LISTO");
        servicio.simular(cuenta, HOY);

        assertThat(sugeridos("LISTO")).isEqualTo(creados);
        verify(opciones).generar(eq(cuenta), argThat(pedido -> "Navidad".equals(pedido.ocasion())),
                eq(OrigenConsumo.ANUNCIO_AUTOMATICO));
        verify(notificaciones).enviarAUsuario(eq(cuenta), eq("Tu anuncio para Navidad está listo"), anyString(), anyMap());
        assertThat(servicio.preferencia(cuenta, HOY).listos()).extracting(AnunciosAutomaticosService.Sugerido::contenidoId)
                .contains(900L);
    }

    @Test
    void unFestivoDesmarcadoNoSeCrea() {
        servicio.guardar(cuenta, true, List.of("NAVIDAD"), HOY);

        servicio.simular(cuenta, HOY);

        verify(opciones, never()).generar(eq(cuenta), argThat(pedido -> "Navidad".equals(pedido.ocasion())), any());
    }

    @Test
    void losEventosPropiosSoloSiTienenLaCasillaMarcada() {
        servicio.guardar(cuenta, true, List.of(), HOY);
        campanas.saveAndFlush(evento("Aniversario de la tienda", false));
        campanas.saveAndFlush(evento("Feria del barrio", true));

        servicio.simular(cuenta, HOY);

        verify(opciones).generar(eq(cuenta), argThat(pedido -> "Feria del barrio".equals(pedido.ocasion())), any());
        verify(opciones, never()).generar(eq(cuenta), argThat(pedido -> "Aniversario de la tienda".equals(pedido.ocasion())), any());
    }

    // Con "Prepárame los anuncios" apagado no se crea nada automático, ni siquiera de un evento marcado.
    @Test
    void conElInterruptorApagadoTampocoSeCreanLosEventos() {
        campanas.saveAndFlush(evento("Feria del barrio", true));

        assertThat(servicio.simular(cuenta, HOY)).isZero();

        verify(opciones, never()).generar(anyLong(), any(), any());
    }

    @Test
    void sinTokensNoGeneraYQuedaAnotado() {
        servicio.guardar(cuenta, true, List.of(), HOY);
        when(limites.consumoDelMes(cuenta)).thenReturn(new ConsumoMesResponse(30000, 30000, 100, "PLAN", "Pro", true, true));

        assertThat(servicio.simular(cuenta, HOY)).isZero();

        verify(opciones, never()).generar(anyLong(), any(), any());
        assertThat(sugeridos("ERROR")).isPositive();
    }

    @Test
    void conProductoElegidoElAnuncioEsDeEseProductoYUsaSuFoto() {
        servicio.guardar(cuenta, true, List.of(), HOY);
        String foto = "data:image/png;base64,iVBORw0KGgo=";
        var preferencia = servicio.guardarProducto(cuenta, "NAVIDAD", "Set de perfumes a S/ 89", foto, HOY);
        assertThat(preferencia.festivos()).filteredOn(f -> f.codigo().equals("NAVIDAD")).singleElement()
                .matches(f -> f.producto() != null && f.producto().conFoto());

        servicio.simular(cuenta, HOY);

        verify(opciones).generar(eq(cuenta), argThat(pedido -> "Navidad".equals(pedido.ocasion())
                && pedido.oferta().startsWith("Set de perfumes a S/ 89") && foto.equals(pedido.foto())
                && pedido.oferta().contains("ambiente de Navidad")), eq(OrigenConsumo.ANUNCIO_AUTOMATICO));
    }

    // Hasta 3 fotos por fecha: se guardan y el anuncio las recibe (la 1.ª como principal, las otras como extra).
    @Test
    void guardaHastaTresFotosYElAnuncioLasUsa() {
        servicio.guardar(cuenta, true, List.of(), HOY);
        String a = "data:image/png;base64,QUFB";
        String b = "data:image/jpeg;base64,QkJC";
        String c = "data:image/png;base64,Q0ND";
        var preferencia = servicio.guardarProducto(cuenta, "NAVIDAD", "Set de perfumes", List.of(a, b, c), HOY);
        assertThat(preferencia.festivos()).filteredOn(f -> f.codigo().equals("NAVIDAD")).singleElement()
                .matches(f -> f.producto().fotos() == 3);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> servicio.guardarProducto(cuenta, "NAVIDAD", "Set", List.of(a, b, c, a), HOY))
                .hasMessageContaining("hasta 3 fotos");

        servicio.simular(cuenta, HOY);

        verify(opciones).generar(eq(cuenta), argThat(pedido -> a.equals(pedido.foto())
                && List.of(b, c).equals(pedido.fotosExtra())), eq(OrigenConsumo.ANUNCIO_AUTOMATICO));
    }

    @Test
    void lasFechasDeComidaNoSalenParaUnaTiendaDeCosmeticosYSuIdeaEsDeBelleza() {
        jdbc.update("INSERT INTO perfil_negocio (usuario_id, nombre_comercial, rubro, publico_objetivo, tono) VALUES (?, ?, ?, ?, ?)",
                cuenta, "Glow Cosméticos", "Cosméticos", "Mujeres jóvenes", "CERCANO");

        var festivos = servicio.guardar(cuenta, true, List.of(), LocalDate.of(2026, 6, 1)).festivos();

        assertThat(festivos).extracting(AnunciosAutomaticosService.Festivo::nombre)
                .doesNotContain("Día del Ceviche", "Día del Pollo a la Brasa", "Día del Café Peruano")
                .contains("Navidad");
        var navidad = com.adbrand.core.calendario.service.FechasPeruanas.delAnio(2026).stream()
                .filter(f -> f.nombre().equals("Navidad")).findFirst().orElseThrow();
        assertThat(navidad.ideaPara("Cosméticos")).contains("belleza").doesNotContain("pavo");
        assertThat(navidad.ideaPara("Ferretería")).contains("casa");
        assertThat(navidad.idea()).doesNotContain("combos");
    }

    @Test
    void sinActivarSeSugiereLaTarjetaNuevoYLaFechaGrandeQueSeAcercaHastaQueLaCierre() {
        var sugerencia = servicio.sugerencia(cuenta, LocalDate.of(2026, 12, 18));
        assertThat(sugerencia.nuevo()).isTrue();
        assertThat(sugerencia.proximaFecha().codigo()).isEqualTo("NAVIDAD");

        servicio.cerrarAviso(cuenta, "NAVIDAD-2026");
        servicio.cerrarAviso(cuenta, "NUEVO");
        var cerrada = servicio.sugerencia(cuenta, LocalDate.of(2026, 12, 18));
        assertThat(cerrada.nuevo()).isFalse();
        // Navidad ya no sale; el siguiente festivo dentro de los 15 días (Fin de Año) sí.
        assertThat(cerrada.proximaFecha().codigo()).isEqualTo("FIN_DE_ANO");
        // Lejos de una fecha grande no hay aviso, y con la función encendida no se sugiere nada.
        assertThat(servicio.sugerencia(cuenta, LocalDate.of(2026, 8, 1)).proximaFecha()).isNull();
        servicio.guardar(cuenta, true, List.of(), HOY);
        assertThat(servicio.sugerencia(cuenta, HOY).nuevo()).isFalse();
    }

    // Cada evento propio tiene su casilla: aparece en la lista marcado o no, y se cambia cuando se quiera.
    @Test
    void cadaEventoPropioSeMarcaODesmarcaCuandoSeQuiera() {
        Campana feria = campanas.saveAndFlush(evento("Feria del barrio", false));
        assertThat(servicio.preferencia(cuenta, HOY).eventos()).filteredOn(e -> e.nombre().equals("Feria del barrio"))
                .singleElement().matches(e -> !e.activo());

        var marcada = servicio.marcarEvento(cuenta, feria.getId(), true, HOY);
        assertThat(marcada.eventos()).filteredOn(e -> e.nombre().equals("Feria del barrio"))
                .singleElement().matches(AnunciosAutomaticosService.Festivo::activo);

        var desmarcada = servicio.marcarEvento(cuenta, feria.getId(), false, HOY);
        assertThat(desmarcada.eventos()).filteredOn(e -> e.nombre().equals("Feria del barrio"))
                .singleElement().matches(e -> !e.activo());
        // Otra empresa no puede cambiarla.
        servicio.marcarEvento(cuenta + 999, feria.getId(), true, HOY);
        assertThat(servicio.preferencia(cuenta, HOY).eventos()).filteredOn(e -> e.nombre().equals("Feria del barrio"))
                .singleElement().matches(e -> !e.activo());
    }

    // Con el interruptor encendido, al marcar un evento aparece al instante el aviso en la campanita; apagado, no.
    @Test
    void alMarcarUnEventoConElInterruptorEncendidoSeAvisaAlInstante() {
        var avisos = mock(com.adbrand.core.notificacion.service.AvisosUsuario.class);
        servicio.setAvisos(avisos);
        Campana feria = campanas.saveAndFlush(evento("Feria del barrio", false));

        servicio.marcarEvento(cuenta, feria.getId(), true, HOY);
        verify(avisos, never()).campanitaYPush(anyLong(), anyString(), any(), anyString(), anyString(), anyString());

        servicio.marcarEvento(cuenta, feria.getId(), false, HOY);
        servicio.guardar(cuenta, true, List.of(), HOY);
        servicio.marcarEvento(cuenta, feria.getId(), true, HOY);
        verify(avisos).campanitaYPush(eq(cuenta), eq("ANUNCIO_SUGERIDO"), any(),
                argThat(titulo -> titulo.startsWith("Prepararemos un anuncio para tu Feria del barrio el ")),
                anyString(), eq("calendario"));
    }

    private Campana evento(String nombre, boolean anuncioAuto) {
        Campana campana = new Campana();
        campana.setUsuarioId(cuenta);
        campana.setNombre(nombre);
        campana.setColor("#4F46E5");
        campana.setTipo(TipoCampana.values()[TipoCampana.values().length - 1]);
        campana.setFechaInicio(HOY.plusDays(2));
        campana.setFechaFin(HOY.plusDays(2));
        campana.setAnuncioAuto(anuncioAuto);
        return campana;
    }
}
