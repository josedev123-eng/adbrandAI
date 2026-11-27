-- Notificaciones (HU 49): Django no puede mandar push. Cuando el moderador decide, Django deja el aviso con
-- push_pendiente = TRUE y Spring, cada minuto, lo manda al celular. Si no llegó a ningún celular y
-- correo_si_no_llega = TRUE (por ejemplo, un anuncio aprobado), Spring lo manda por correo.
ALTER TABLE aviso_usuario ADD COLUMN push_pendiente BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE aviso_usuario ADD COLUMN correo_si_no_llega BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX ix_aviso_usuario_push_pendiente ON aviso_usuario (push_pendiente) WHERE push_pendiente;
