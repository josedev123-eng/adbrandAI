-- Interacciones de cada anuncio: qué hace la gente y el dueño con él. Se cuentan:
--   CLIC_WHATSAPP: alguien tocó "Pide por WhatsApp" (el enlace del anuncio pasa por AdBrand y luego abre WhatsApp);
--   COPIADO, COMPARTIDO y DESCARGA: el dueño copió el texto, lo compartió o descargó la imagen o el video.
-- Se ven en Métricas (app móvil) por periodo, por tipo y los anuncios con más interacciones.
CREATE TABLE interaccion_anuncio (
    id           BIGSERIAL   PRIMARY KEY,
    usuario_id   BIGINT      NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    contenido_id BIGINT      NOT NULL REFERENCES contenido(id) ON DELETE CASCADE,
    tipo         VARCHAR(20) NOT NULL CHECK (tipo IN ('CLIC_WHATSAPP', 'COPIADO', 'COMPARTIDO', 'DESCARGA')),
    red          VARCHAR(20),
    fecha        TIMESTAMP   NOT NULL DEFAULT now()
);

CREATE INDEX ix_interaccion_usuario_fecha ON interaccion_anuncio (usuario_id, fecha DESC);
