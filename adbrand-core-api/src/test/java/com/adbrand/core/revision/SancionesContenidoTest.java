package com.adbrand.core.revision;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.adbrand.core.auth.entity.Usuario;
import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.revision.service.FiltroContenido;
import com.adbrand.core.revision.service.SancionesContenido;
import com.adbrand.core.shared.error.SolicitudInvalidaException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Moderación (V87): el pedido con palabras prohibidas se rechaza y se anota; a la 3.ª vez en 30 días la cuenta se
// suspende 3 días y, al terminar, se reactiva sola. Base local real; cada prueba se deshace al terminar.
@SpringBootTest
@Transactional
class SancionesContenidoTest {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FiltroContenido filtro;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private com.adbrand.core.notificacion.service.AvisosUsuario avisos;

    private Long cuenta;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setNombreEmpresa("Bodega Insistente");
        usuario.setCorreo("sanciones.prueba@adbrand.pe");
        usuario.setContrasenaHash("$2a$10$hashDePruebaQueNoSeUsaParaEntrar.............");
        cuenta = usuarios.saveAndFlush(usuario).getId();
    }

    private SancionesContenido sancionesEl(String instante) {
        return new SancionesContenido(filtro, jdbc, Clock.fixed(Instant.parse(instante), LIMA));
    }

    private String estado() {
        return jdbc.queryForObject("SELECT estado FROM usuario WHERE id = ?", String.class, cuenta);
    }

    @Test
    void unPedidoLimpioPasaYUnoConPalabrasProhibidasSeRechazaYSeAnota() {
        var sanciones = sancionesEl("2026-12-01T15:00:00Z");
        sanciones.revisarPedido(cuenta, "2x1 en panetones esta Navidad");

        assertThatThrownBy(() -> sanciones.revisarPedido(cuenta, "Vendo marihuana barata"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("no están permitidos");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM infraccion_contenido WHERE usuario_id = ?", Integer.class, cuenta))
                .isEqualTo(1);
        assertThat(estado()).isEqualTo("ACTIVO");
    }

    @Test
    void alaTerceraVezSeSuspendeTresDiasYDespuesSeReactivaSola() {
        var sanciones = sancionesEl("2026-12-01T15:00:00Z");
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> sanciones.revisarPedido(cuenta, "Oferta para idiotas"))
                    .hasMessageContaining("no están permitidos");
        }
        assertThatThrownBy(() -> sanciones.revisarPedido(cuenta, "Oferta para idiotas"))
                .hasMessageContaining("suspendida por 3 días");

        assertThat(estado()).isEqualTo("INACTIVO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM alerta_admin WHERE usuario_id = ? AND tipo = 'SUSPENSION_AUTOMATICA'",
                Integer.class, cuenta)).isEqualTo(1);

        sancionesEl("2026-12-03T15:00:00Z").reactivarVencidas();
        assertThat(estado()).isEqualTo("INACTIVO");
        var alTerminar = sancionesEl("2026-12-04T15:01:00Z");
        alTerminar.setAvisos(avisos);
        alTerminar.reactivarVencidas();
        assertThat(estado()).isEqualTo("ACTIVO");
        // Se le avisa que ya puede volver a entrar.
        assertThat(avisos.bandeja(cuenta).avisos()).extracting(a -> a.titulo()).contains("Tu cuenta ya está activa");
    }
}
