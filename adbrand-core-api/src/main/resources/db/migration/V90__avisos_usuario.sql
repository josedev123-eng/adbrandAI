-- Notificaciones: cada aviso para la empresa queda guardado aquí (la campanita 🔔 de la web). Además se manda push
-- al celular (Firebase) y, si es importante o la empresa no tiene la app, por correo (Gmail). Lo escriben Spring
-- (anuncio listo, recordatorios, tokens, pagos, suspensión) y Django (decisión del moderador).
CREATE TABLE aviso_usuario (
    id          BIGSERIAL    PRIMARY KEY,
    usuario_id  BIGINT       NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    tipo        VARCHAR(30)  NOT NULL,              -- ANUNCIO_SUGERIDO, CAMPANA, SUSCRIPCION, TOKENS, PAGO, MODERACION, CUENTA
    titulo      VARCHAR(150) NOT NULL,
    cuerpo      VARCHAR(500) NOT NULL,
    pantalla    VARCHAR(40),                        -- a dónde lleva en la web (misAnuncios, calendario, planes…)
    leido       BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha       TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX ix_aviso_usuario_fecha ON aviso_usuario (usuario_id, fecha DESC);
