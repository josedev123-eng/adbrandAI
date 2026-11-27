package com.adbrand.core.contenido;

import static org.assertj.core.api.Assertions.assertThat;

import com.adbrand.core.auth.entity.Usuario;
import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.contenido.service.PublicacionService;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// INDECOPI: si el anuncio está en el calendario, "Válido hasta" se propone con esa fecha (el fin de su campaña o la
// fecha programada). Si se creó solo en Crear anuncio, no se propone nada. Base local real; se deshace al terminar.
@SpringBootTest
@Transactional
class VigenciaSugeridaTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PublicacionService publicaciones;

    private Long cuenta;
    private Long anuncio;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setNombreEmpresa("Cafetería Vigencia");
        usuario.setCorreo("vigencia.prueba@adbrand.pe");
        usuario.setContrasenaHash("$2a$10$hashDePruebaQueNoSeUsaParaEntrar.............");
        cuenta = usuarios.saveAndFlush(usuario).getId();
        anuncio = jdbc.queryForObject("""
                INSERT INTO contenido (usuario_id, tipo, red_social, tono, oferta, texto, estado)
                VALUES (?, 'ANUNCIO', 'INSTAGRAM', 'CERCANO', '20% en cafés', 'Texto', 'APROBADO') RETURNING id""",
                Long.class, cuenta);
    }

    @Test
    void sinCalendarioNoSeProponeFecha() {
        assertThat(publicaciones.vigenciaSugerida(anuncio)).isNull();
    }

    @Test
    void programadoEnUnaCampanaSeProponeElFinDeLaCampana() {
        LocalDate dia = LocalDate.now().plusDays(3);
        LocalDate fin = LocalDate.now().plusDays(10);
        Long campana = jdbc.queryForObject("""
                INSERT INTO campana (usuario_id, nombre, color, tipo, fecha_inicio, fecha_fin)
                VALUES (?, 'Navidad', '#4F46E5', 'CAMPANA', ?, ?) RETURNING id""", Long.class, cuenta, dia, fin);
        jdbc.update("""
                INSERT INTO publicacion_programada (usuario_id, titulo, red_social, fecha, hora, contenido_id, campana_id)
                VALUES (?, 'Promo', 'INSTAGRAM', ?, '10:00', ?, ?)""", cuenta, dia, anuncio, campana);

        assertThat(publicaciones.vigenciaSugerida(anuncio)).isEqualTo(fin.toString());
    }

    @Test
    void programadoSinCampanaSeProponeElDiaDePublicacion() {
        LocalDate dia = LocalDate.now().plusDays(5);
        jdbc.update("""
                INSERT INTO publicacion_programada (usuario_id, titulo, red_social, fecha, hora, contenido_id)
                VALUES (?, 'Promo', 'INSTAGRAM', ?, '10:00', ?)""", cuenta, dia, anuncio);

        assertThat(publicaciones.vigenciaSugerida(anuncio)).isEqualTo(dia.toString());
    }
}
