package com.adbrand.core.metricas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.adbrand.core.auth.entity.Usuario;
import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.metricas.service.InteraccionesService;
import com.adbrand.core.shared.error.SolicitudInvalidaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Interacciones (V88): el clic en "Pide por WhatsApp" se cuenta y lleva a WhatsApp con el mensaje; copiar, compartir
// y descargar los avisa la app. Métricas las suma por tipo y muestra los anuncios destacados.
@SpringBootTest
@Transactional
class InteraccionesTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private InteraccionesService interacciones;

    private Long cuenta;
    private Long anuncio;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setNombreEmpresa("Cafetería Clics");
        usuario.setCorreo("interacciones.prueba@adbrand.pe");
        usuario.setTelefono("987654321");
        usuario.setContrasenaHash("$2a$10$hashDePruebaQueNoSeUsaParaEntrar.............");
        cuenta = usuarios.saveAndFlush(usuario).getId();
        anuncio = jdbc.queryForObject("""
                INSERT INTO contenido (usuario_id, tipo, red_social, tono, oferta, texto, estado)
                VALUES (?, 'ANUNCIO', 'INSTAGRAM', 'CERCANO', '2x1 en capuchinos', 'Texto', 'APROBADO') RETURNING id""",
                Long.class, cuenta);
    }

    @Test
    void elClicEnWhatsappSeCuentaYLlevaAWhatsappConElMensaje() {
        var destino = interacciones.clicWhatsapp(anuncio, "instagram");

        assertThat(destino).hasValueSatisfying(url -> assertThat(url).startsWith("https://wa.me/51987654321?text=")
                .contains("2x1%20en%20capuchinos"));
        assertThat(interacciones.resumen(cuenta, null, null).clicsWhatsapp()).isEqualTo(1);
    }

    @Test
    void suma_porTipoYMuestraLosAnunciosDestacados() {
        interacciones.registrar(cuenta, anuncio, "COPIADO", null);
        interacciones.registrar(cuenta, anuncio, "COMPARTIDO", "WHATSAPP");
        interacciones.clicWhatsapp(anuncio, null);

        var resumen = interacciones.resumen(cuenta, null, null);

        assertThat(resumen.total()).isEqualTo(3);
        assertThat(resumen.copiados()).isEqualTo(1);
        assertThat(resumen.compartidos()).isEqualTo(1);
        assertThat(resumen.destacados()).singleElement()
                .matches(d -> d.contenidoId().equals(anuncio) && d.total() == 3 && d.clicsWhatsapp() == 1);
    }

    @Test
    void noSeRegistraEnElAnuncioDeOtraEmpresaNiUnTipoInventado() {
        assertThatThrownBy(() -> interacciones.registrar(cuenta + 999, anuncio, "COPIADO", null))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> interacciones.registrar(cuenta, anuncio, "LIKE", null))
                .isInstanceOf(SolicitudInvalidaException.class);
    }
}
