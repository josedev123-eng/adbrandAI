package com.adbrand.core.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.adbrand.core.auth.entity.Usuario;
import com.adbrand.core.auth.repository.UsuarioRepository;
import com.adbrand.core.ia.dto.ConsumoMesResponse;
import com.adbrand.core.ia.service.AlertasCupoIa;
import com.adbrand.core.ia.service.LimiteConsumoIa;
import com.adbrand.core.notificacion.service.ServicioCorreo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// HU 19: alerta al administrador cuando una empresa llega al aviso de su cupo de tokens o lo agota.
// Con la base local real (V80) para probar que no se repite en el mes; cada prueba se deshace al terminar.
@SpringBootTest
@Transactional
class AlertasCupoTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UsuarioRepository usuarios;

    private LimiteConsumoIa limites;
    private ServicioCorreo correo;
    private AlertasCupoIa alertas;
    private Long empresa;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setNombreEmpresa("Panadería Alertas");
        usuario.setCorreo("alertas.cupo@adbrand.pe");
        usuario.setContrasenaHash("$2a$10$hashDePruebaQueNoSeUsaParaEntrar.............");
        empresa = usuarios.saveAndFlush(usuario).getId();
        limites = mock(LimiteConsumoIa.class);
        correo = mock(ServicioCorreo.class);
        alertas = new AlertasCupoIa(limites, jdbc, correo);
    }

    private int alertas(String tipo) {
        return jdbc.queryForObject("SELECT count(*) FROM alerta_admin WHERE usuario_id = ? AND tipo = ?", Integer.class,
                empresa, tipo);
    }

    @Test
    void alLlegarAlAvisoCreaUnaSolaAlertaEnElMes() {
        when(limites.consumoDelMes(empresa)).thenReturn(new ConsumoMesResponse(24000, 30000, 80, "PLAN", "Básico", true, false));

        alertas.revisar(empresa);
        alertas.revisar(empresa);

        assertThat(alertas("CUPO_AVISO")).isEqualTo(1);
        String mensaje = jdbc.queryForObject("SELECT mensaje FROM alerta_admin WHERE usuario_id = ?", String.class, empresa);
        assertThat(mensaje).contains("Panadería Alertas").contains("80 %");
    }

    @Test
    void alAgotarseCreaOtraAlertaDistinta() {
        when(limites.consumoDelMes(empresa))
                .thenReturn(new ConsumoMesResponse(24000, 30000, 80, "PLAN", "Básico", true, false))
                .thenReturn(new ConsumoMesResponse(30000, 30000, 100, "PLAN", "Básico", true, true));

        alertas.revisar(empresa);
        alertas.revisar(empresa);

        assertThat(alertas("CUPO_AVISO")).isEqualTo(1);
        assertThat(alertas("CUPO_AGOTADO")).isEqualTo(1);
    }

    @Test
    void sinLlegarAlAvisoNoHayAlertaNiCorreo() {
        when(limites.consumoDelMes(empresa)).thenReturn(new ConsumoMesResponse(1000, 30000, 3, "PLAN", "Básico", false, false));

        alertas.revisar(empresa);

        assertThat(alertas("CUPO_AVISO")).isZero();
        verify(correo, never()).enviar(anyString(), anyString(), anyString());
    }

    @Test
    void avisaPorCorreoALosAdministradoresUnaSolaVez() {
        Integer rolTecnico = jdbc.queryForObject("SELECT id FROM rol WHERE nombre = 'TECNICO'", Integer.class);
        jdbc.update("INSERT INTO usuario_admin (nombres, apellidos, correo, contrasena, rol_id) VALUES (?, ?, ?, ?, ?)",
                "Técnico", "Prueba", "tecnico.alertas@adbrand.pe", "x", rolTecnico);
        when(limites.consumoDelMes(empresa)).thenReturn(new ConsumoMesResponse(30000, 30000, 100, "PLAN", "Básico", true, true));

        alertas.revisar(empresa);
        alertas.revisar(empresa);

        verify(correo, times(1)).enviar(org.mockito.ArgumentMatchers.eq("tecnico.alertas@adbrand.pe"),
                contains("agotó"), contains("Panadería Alertas"));
    }
}
