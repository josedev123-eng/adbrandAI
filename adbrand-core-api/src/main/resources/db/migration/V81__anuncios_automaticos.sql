-- HU 34 y 35 (calendario): anuncios automáticos. Unos días antes de un festivo (o de un evento propio marcado), la
-- IA crea un anuncio con el kit activo y avisa al dueño para que lo revise y lo programe. Nunca se publica solo.

-- Preferencia por cuenta: apagada por defecto. Al encenderla, todos los festivos quedan activos; el dueño desmarca
-- los que no quiera (se guardan los códigos excluidos, separados por coma).
CREATE TABLE preferencia_anuncio_auto (
    usuario_id          BIGINT    PRIMARY KEY REFERENCES usuario(id) ON DELETE CASCADE,
    activo              BOOLEAN   NOT NULL DEFAULT FALSE,
    festivos_excluidos  TEXT      NOT NULL DEFAULT '',
    actualizado_en      TIMESTAMP NOT NULL DEFAULT now()
);

-- Eventos propios (por ejemplo, "Aniversario de la tienda"): la casilla viene desmarcada.
ALTER TABLE campana ADD COLUMN anuncio_auto BOOLEAN NOT NULL DEFAULT FALSE;

-- Cada anuncio automático creado: uno solo por cuenta, motivo y fecha (aunque el programador corra dos veces).
CREATE TABLE anuncio_sugerido (
    id              BIGSERIAL    PRIMARY KEY,
    usuario_id      BIGINT       NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    origen          VARCHAR(20)  NOT NULL CHECK (origen IN ('FESTIVO', 'CAMPANA')),
    clave           VARCHAR(80)  NOT NULL,
    nombre          VARCHAR(120) NOT NULL,
    fecha           DATE         NOT NULL,
    contenido_id    BIGINT,
    estado          VARCHAR(10)  NOT NULL CHECK (estado IN ('LISTO', 'ERROR')),
    error           VARCHAR(300),
    fecha_creacion  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ux_anuncio_sugerido_uno_por_fecha UNIQUE (usuario_id, clave, fecha)
);

-- Los tokens de estos anuncios se registran con su propio origen.
DO $$
DECLARE nombre_restriccion TEXT;
BEGIN
    SELECT conname INTO nombre_restriccion FROM pg_constraint
    WHERE conrelid = 'consumo_token'::regclass AND contype = 'c' AND pg_get_constraintdef(oid) LIKE '%origen%';
    IF nombre_restriccion IS NOT NULL THEN
        EXECUTE 'ALTER TABLE consumo_token DROP CONSTRAINT ' || quote_ident(nombre_restriccion);
    END IF;
END $$;
ALTER TABLE consumo_token ADD CONSTRAINT consumo_token_origen_check
    CHECK (origen IN ('ANUNCIO', 'REGENERAR_ANUNCIO', 'KIT_MARCA', 'ANUNCIO_AUTOMATICO'));
