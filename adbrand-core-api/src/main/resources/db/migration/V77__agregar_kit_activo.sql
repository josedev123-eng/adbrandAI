-- Mejora "Kit de marca activo": una cuenta puede tener varios kits, pero uno solo es el que usan los anuncios,
-- la imagen final, el video, el afiche y el avatar. Antes se tomaba el editado más reciente, y editar un kit viejo
-- cambiaba la marca de los anuncios sin aviso.
ALTER TABLE kit_marca ADD COLUMN activo BOOLEAN NOT NULL DEFAULT FALSE;

-- Para que nada cambie de comportamiento: el kit más reciente de cada cuenta queda como activo.
UPDATE kit_marca k
SET activo = TRUE
WHERE k.id = (
    SELECT k2.id
    FROM kit_marca k2
    WHERE k2.usuario_id = k.usuario_id
    ORDER BY k2.fecha_actualizacion DESC, k2.id DESC
    LIMIT 1
);

-- Un solo kit activo por cuenta.
CREATE UNIQUE INDEX ux_kit_marca_un_activo_por_cuenta ON kit_marca (usuario_id) WHERE activo;
