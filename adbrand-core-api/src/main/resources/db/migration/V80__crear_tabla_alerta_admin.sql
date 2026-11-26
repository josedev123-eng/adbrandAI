-- HU 19 (límite de tokens): alertas para los administradores cuando una empresa llega al porcentaje de aviso de su
-- cupo mensual de IA (CUPO_AVISO) o lo agota (CUPO_AGOTADO). Una sola por empresa, por mes y por tipo.
-- La crea Spring al registrar el consumo; Django la lee y marca "leida".
CREATE TABLE alerta_admin (
    id          BIGSERIAL    PRIMARY KEY,
    tipo        VARCHAR(30)  NOT NULL CHECK (tipo IN ('CUPO_AVISO', 'CUPO_AGOTADO')),
    usuario_id  BIGINT       NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    periodo     CHAR(7)      NOT NULL,              -- mes en hora de Lima, "AAAA-MM"
    mensaje     VARCHAR(300) NOT NULL,
    leida       BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha       TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ux_alerta_admin_una_por_mes UNIQUE (tipo, usuario_id, periodo)
);

CREATE INDEX ix_alerta_admin_no_leidas ON alerta_admin (leida, fecha DESC);
