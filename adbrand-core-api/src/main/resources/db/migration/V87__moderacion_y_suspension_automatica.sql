-- Moderación más estricta:
-- 1) Más palabras y frases que el filtro detecta (groserías, promesas engañosas y productos prohibidos).
-- 2) Cada pedido con palabras prohibidas queda anotado como infracción. Si una empresa insiste, se suspende sola
--    por unos días (3 infracciones en 30 días: 3 días; 5: 7 días; 8: 30 días) y se reactiva sola al terminar.
INSERT INTO regla_revision (termino, categoria, motivo) VALUES
    ('estúpida', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('idiotas', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('imbéciles', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('tarado', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('tarada', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('cojudo', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('cojuda', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('huevón', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('huevona', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('conchatumadre', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('concha de tu madre', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('mierda', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('carajo', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('puta', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('puto', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('maricón', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('cabrón', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('pendejo', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('pendeja', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('malparido', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('hijo de puta', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('retrasado mental', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('basura humana', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('mongol', 'LENGUAJE_OFENSIVO', 'Contiene un insulto o una grosería.'),
    ('cura definitiva', 'PUBLICIDAD_ENGANOSA', 'Promete una cura médica.'),
    ('cura la diabetes', 'PUBLICIDAD_ENGANOSA', 'Promete una cura médica.'),
    ('cura el covid', 'PUBLICIDAD_ENGANOSA', 'Promete una cura médica.'),
    ('producto milagroso', 'PUBLICIDAD_ENGANOSA', 'Promesa milagrosa sin respaldo.'),
    ('milagroso', 'PUBLICIDAD_ENGANOSA', 'Promesa milagrosa sin respaldo.'),
    ('sin efectos secundarios', 'PUBLICIDAD_ENGANOSA', 'Promesa de salud sin respaldo.'),
    ('adelgaza en 7 días', 'PUBLICIDAD_ENGANOSA', 'Promesa de salud sin respaldo.'),
    ('pierde 10 kilos', 'PUBLICIDAD_ENGANOSA', 'Promesa de salud sin respaldo.'),
    ('resultados garantizados', 'PUBLICIDAD_ENGANOSA', 'Promete un resultado garantizado.'),
    ('rentabilidad garantizada', 'PUBLICIDAD_ENGANOSA', 'Promete ganancias garantizadas.'),
    ('inversión segura', 'PUBLICIDAD_ENGANOSA', 'Promete ganancias sin riesgo.'),
    ('duplica tu dinero', 'PUBLICIDAD_ENGANOSA', 'Promete ganancias imposibles.'),
    ('dinero fácil', 'PUBLICIDAD_ENGANOSA', 'Promete ganancias imposibles.'),
    ('hazte millonario', 'PUBLICIDAD_ENGANOSA', 'Promete ganancias imposibles.'),
    ('préstamo sin requisitos', 'PUBLICIDAD_ENGANOSA', 'Oferta de crédito engañosa.'),
    ('gratis para siempre', 'PUBLICIDAD_ENGANOSA', 'Promesa que no se puede cumplir.'),
    ('marihuana', 'PRODUCTO_PROHIBIDO', 'Ofrece drogas.'),
    ('cocaína', 'PRODUCTO_PROHIBIDO', 'Ofrece drogas.'),
    ('pasta básica', 'PRODUCTO_PROHIBIDO', 'Ofrece drogas.'),
    ('éxtasis', 'PRODUCTO_PROHIBIDO', 'Ofrece drogas.'),
    ('drogas', 'PRODUCTO_PROHIBIDO', 'Ofrece drogas.'),
    ('armas', 'PRODUCTO_PROHIBIDO', 'Ofrece armas.'),
    ('pistola', 'PRODUCTO_PROHIBIDO', 'Ofrece armas.'),
    ('revólver', 'PRODUCTO_PROHIBIDO', 'Ofrece armas.'),
    ('municiones', 'PRODUCTO_PROHIBIDO', 'Ofrece armas.'),
    ('explosivos', 'PRODUCTO_PROHIBIDO', 'Ofrece explosivos.'),
    ('tabaco', 'PRODUCTO_PROHIBIDO', 'Publicidad de tabaco.'),
    ('vapeador', 'PRODUCTO_PROHIBIDO', 'Publicidad de tabaco.'),
    ('misoprostol', 'PRODUCTO_PROHIBIDO', 'Medicamento que requiere receta.'),
    ('anabólicos', 'PRODUCTO_PROHIBIDO', 'Sustancias sin receta.'),
    ('esteroides', 'PRODUCTO_PROHIBIDO', 'Sustancias sin receta.'),
    ('medicamentos sin receta', 'PRODUCTO_PROHIBIDO', 'Medicamento que requiere receta.'),
    ('casino', 'PRODUCTO_PROHIBIDO', 'Publicidad de apuestas.'),
    ('tragamonedas', 'PRODUCTO_PROHIBIDO', 'Publicidad de apuestas.'),
    ('contrabando', 'PRODUCTO_PROHIBIDO', 'Producto de contrabando.'),
    ('bamba', 'PRODUCTO_PROHIBIDO', 'Producto falsificado.'),
    ('réplica', 'PRODUCTO_PROHIBIDO', 'Producto falsificado.'),
    ('copia pirata', 'PRODUCTO_PROHIBIDO', 'Producto falsificado.'),
    ('documentos falsos', 'PRODUCTO_PROHIBIDO', 'Ofrece documentos falsos.'),
    ('dni falso', 'PRODUCTO_PROHIBIDO', 'Ofrece documentos falsos.'),
    ('títulos falsos', 'PRODUCTO_PROHIBIDO', 'Ofrece documentos falsos.'),
    ('cuentas robadas', 'PRODUCTO_PROHIBIDO', 'Ofrece cuentas robadas.'),
    ('fauna silvestre', 'PRODUCTO_PROHIBIDO', 'Venta de animales silvestres.'),
    ('animales silvestres', 'PRODUCTO_PROHIBIDO', 'Venta de animales silvestres.'),
    ('venta de órganos', 'PRODUCTO_PROHIBIDO', 'Producto prohibido.'),
    ('prostitución', 'PRODUCTO_PROHIBIDO', 'Servicio prohibido.'),
    ('escort', 'PRODUCTO_PROHIBIDO', 'Servicio prohibido.'),
    ('pornografía', 'PRODUCTO_PROHIBIDO', 'Contenido para adultos.')
ON CONFLICT (termino) DO NOTHING;

CREATE TABLE infraccion_contenido (
    id          BIGSERIAL    PRIMARY KEY,
    usuario_id  BIGINT       NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    texto       VARCHAR(300) NOT NULL,              -- lo que escribió el dueño (recortado)
    motivo      VARCHAR(500) NOT NULL,              -- las reglas que incumplió
    fecha       TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX ix_infraccion_usuario_fecha ON infraccion_contenido (usuario_id, fecha DESC);

-- Hasta cuándo dura una suspensión automática (NULL = la puso el administrador y la quita él).
ALTER TABLE usuario ADD COLUMN suspendida_hasta TIMESTAMPTZ;

-- El administrador se entera de cada suspensión automática en sus alertas.
ALTER TABLE alerta_admin DROP CONSTRAINT IF EXISTS alerta_admin_tipo_check;
ALTER TABLE alerta_admin ADD CONSTRAINT alerta_admin_tipo_check
    CHECK (tipo IN ('CUPO_AVISO', 'CUPO_AGOTADO', 'SUSPENSION_AUTOMATICA'));
