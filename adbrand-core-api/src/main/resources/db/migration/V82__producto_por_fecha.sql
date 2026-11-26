-- HU 35 (anuncios automáticos): el producto que el dueño quiere promocionar en una fecha (festivo o evento propio):
-- una foto (data URL, opcional) y una línea con el producto y la oferta. El anuncio automático los usa.
CREATE TABLE producto_auto (
    usuario_id      BIGINT       NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    clave           VARCHAR(80)  NOT NULL,        -- código del festivo (NAVIDAD) o CAMPANA_<id>
    descripcion     VARCHAR(150) NOT NULL,
    foto            TEXT,
    actualizado_en  TIMESTAMP    NOT NULL DEFAULT now(),
    PRIMARY KEY (usuario_id, clave)
);
