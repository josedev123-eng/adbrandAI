package com.adbrand.core.notificacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.adbrand.core.auth.entity.Usuario;
import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.notificacion.entity.TipoNotificacion;
import com.adbrand.core.notificacion.service.AvisosUsuario;
import com.adbrand.core.notificacion.service.ServicioCorreo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

// Notificaciones: cada aviso queda en la campanita de la web; si no llegó al celular (o es importante) también va
// por correo. Base local real; cada prueba se deshace al terminar. El correo es simulado.
@SpringBootTest
@Transactional
class AvisosUsuarioTest {

    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private AvisosUsuario avisos;
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired
    private com.adbrand.core.notificacion.recordatorio.ProgramadorPublicarHoy publicarHoy;
    @MockitoBean
    private ServicioCorreo correo;

    private Long cuenta;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setNombreEmpresa("Cafetería Avisos");
        usuario.setCorreo("avisos.prueba@adbrand.pe");
        usuario.setContrasenaHash("$2a$10$hashDePruebaQueNoSeUsaParaEntrar.............");
        cuenta = usuarios.saveAndFlush(usuario).getId();
    }

    @Test
    void sinLaAppElAvisoQuedaEnLaCampanitaYLlegaPorCorreo() {
        avisos.avisar(cuenta, "ANUNCIO_SUGERIDO", TipoNotificacion.ANUNCIO_SUGERIDO, "Tu anuncio para Navidad está listo",
                "Revísalo y prográmalo.", "misAnuncios", false, null);

        var bandeja = avisos.bandeja(cuenta);
        assertThat(bandeja.sinLeer()).isEqualTo(1);
        assertThat(bandeja.avisos()).singleElement()
                .matches(a -> a.titulo().equals("Tu anuncio para Navidad está listo") && a.pantalla().equals("misAnuncios"));
        verify(correo).enviar(eq("avisos.prueba@adbrand.pe"), eq("AdBrand.AI: Tu anuncio para Navidad está listo"),
                contains("/mis-anuncios"));
    }

    @Test
    void siLlegoAlCelularYNoEsImportanteNoSeMandaCorreo() {
        avisos.despuesDelPush(cuenta, "CAMPANA", TipoNotificacion.CAMPANA, "Hoy empieza tu campaña", "Publica hoy.",
                "calendario", false, 1);

        verify(correo, never()).enviar(anyString(), anyString(), anyString());
        assertThat(avisos.bandeja(cuenta).sinLeer()).isEqualTo(1);
    }

    // Lo que deja Django (moderador): Spring lo manda al celular y, si no llegó y se pidió, por correo.
    @Test
    void losAvisosPendientesDeDjangoSeMandanYSinAppVanPorCorreo() {
        jdbc.update("""
                INSERT INTO aviso_usuario (usuario_id, tipo, titulo, cuerpo, pantalla, push_pendiente, correo_si_no_llega)
                VALUES (?, 'MODERACION', 'Tu anuncio fue aprobado', 'Ya puedes programarlo.', 'misAnuncios', TRUE, TRUE)""",
                cuenta);

        avisos.enviarPendientes();

        verify(correo).enviar(eq("avisos.prueba@adbrand.pe"), eq("AdBrand.AI: Tu anuncio fue aprobado"), anyString());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM aviso_usuario WHERE usuario_id = ? AND push_pendiente",
                Integer.class, cuenta)).isZero();
    }

    // Cada mañana: lo programado para hoy llega como recordatorio (campanita y, sin app, correo).
    @Test
    void recuerdaLoQueTocaPublicarHoy() {
        java.time.LocalDate hoy = java.time.LocalDate.of(2026, 12, 20);
        jdbc.update("""
                INSERT INTO publicacion_programada (usuario_id, titulo, red_social, fecha, hora)
                VALUES (?, 'Promo capuchino', 'INSTAGRAM', ?, '10:00')""", cuenta, hoy);

        assertThat(publicarHoy.recordar(hoy)).isEqualTo(1);

        assertThat(avisos.bandeja(cuenta).avisos()).singleElement()
                .matches(a -> a.titulo().equals("Hoy toca publicar") && a.cuerpo().contains("Promo capuchino a las 10:00"));
    }

    @Test
    void seMarcanComoLeidos() {
        avisos.despuesDelPush(cuenta, "PAGO", TipoNotificacion.SISTEMA, "Tu plan Pro está activo", "Gracias.", "planes", false, 1);
        avisos.despuesDelPush(cuenta, "TOKENS", TipoNotificacion.SISTEMA, "Ya usaste el 80 %", "Te queda poco.", "planes", false, 1);
        Long primero = avisos.bandeja(cuenta).avisos().get(1).id();

        avisos.marcarLeido(cuenta, primero);
        assertThat(avisos.bandeja(cuenta).sinLeer()).isEqualTo(1);
        // Otra empresa no puede marcar los avisos ajenos.
        avisos.marcarTodos(cuenta + 999);
        assertThat(avisos.bandeja(cuenta).sinLeer()).isEqualTo(1);
        avisos.marcarTodos(cuenta);
        assertThat(avisos.bandeja(cuenta).sinLeer()).isZero();
    }
}
