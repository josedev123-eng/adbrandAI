package com.adbrand.core.brandkit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adbrand.core.auth.entity.Usuario;
import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.auth.service.ServicioJwt;
import com.adbrand.core.brandkit.entity.KitMarca;
import com.adbrand.core.brandkit.repository.KitMarcaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

// Mejora "Kit de marca activo" (V77): una cuenta puede tener varios kits, pero los anuncios usan uno solo, el activo.
// Usa la base local con la migración real (índice único parcial); cada prueba se deshace al terminar.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class KitActivoTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private KitMarcaRepository kits;
    @Autowired
    private ServicioJwt jwt;

    private Usuario duenio;
    private Usuario otraEmpresa;
    private KitMarca viejo;
    private KitMarca nuevo;

    @BeforeEach
    void preparar() {
        duenio = usuarios.saveAndFlush(cuenta("duenio.kitactivo@adbrand.pe"));
        otraEmpresa = usuarios.saveAndFlush(cuenta("otra.kitactivo@adbrand.pe"));
        viejo = kits.saveAndFlush(kit(duenio, "Panadería clásica", false));
        nuevo = kits.saveAndFlush(kit(duenio, "Panadería moderna", true));
    }

    private Usuario cuenta(String correo) {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setNombreEmpresa("Empresa " + correo);
        usuario.setCorreo(correo);
        usuario.setContrasenaHash("$2a$10$hashDePruebaQueNoSeUsaParaEntrar.............");
        return usuario;
    }

    private KitMarca kit(Usuario usuario, String nombre, boolean activo) {
        KitMarca kit = new KitMarca();
        kit.setUsuarioId(usuario.getId());
        kit.setNombreNegocio(nombre);
        kit.setSector("Panadería");
        kit.setEstiloVisual("MODERNO");
        kit.setActivo(activo);
        return kit;
    }

    @Test
    void losAnunciosUsanElKitActivoAunqueOtroSeHayaEditadoDespues() {
        // Editar el kit viejo lo vuelve "el más reciente", pero no el activo.
        viejo.setVozMarca("Cercana");
        kits.saveAndFlush(viejo);

        assertThat(kits.kitActivo(duenio.getId())).get().extracting(KitMarca::getNombreNegocio)
                .isEqualTo("Panadería moderna");
    }

    @Test
    void usarOtroKitDesactivaElAnteriorYQuedaUnoSolo() throws Exception {
        mvc.perform(put("/api/kit-marca/" + viejo.getId() + "/activo")
                        .header("Authorization", "Bearer " + jwt.generar(duenio)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));

        assertThat(kits.kitActivo(duenio.getId())).get().extracting(KitMarca::getId).isEqualTo(viejo.getId());
        assertThat(kits.findByUsuarioId(duenio.getId())).filteredOn(KitMarca::isActivo).hasSize(1);
        mvc.perform(get("/api/kit-marca").header("Authorization", "Bearer " + jwt.generar(duenio)))
                .andExpect(jsonPath("$[?(@.id == " + nuevo.getId() + ")].activo").value(false));
    }

    @Test
    void nadiePuedeActivarElKitDeOtraEmpresa() throws Exception {
        mvc.perform(put("/api/kit-marca/" + viejo.getId() + "/activo")
                        .header("Authorization", "Bearer " + jwt.generar(otraEmpresa)))
                .andExpect(status().isNotFound());

        assertThat(kits.kitActivo(duenio.getId())).get().extracting(KitMarca::getId).isEqualTo(nuevo.getId());
    }

    @Test
    void laBaseNoPermiteDosKitsActivosEnLaMismaCuenta() {
        assertThatThrownBy(() -> kits.saveAndFlush(kit(duenio, "Otro activo", true)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sinKitMarcadoSeUsaElMasReciente() {
        Usuario sinActivo = usuarios.saveAndFlush(cuenta("sin.activo@adbrand.pe"));
        kits.saveAndFlush(kit(sinActivo, "Único kit", false));

        assertThat(kits.kitActivo(sinActivo.getId())).get().extracting(KitMarca::getNombreNegocio)
                .isEqualTo("Único kit");
    }
}
