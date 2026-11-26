-- HU 66: editar el video con IA sin gastar. Se guarda la animación original de la IA (sin texto encima) para volver a
-- ponerle otro titular o quitar el cierre de marca las veces que se quiera.
ALTER TABLE video_ia ADD COLUMN video_original BYTEA;
ALTER TABLE video_ia ADD COLUMN titular VARCHAR(150);
ALTER TABLE video_ia ADD COLUMN con_marca BOOLEAN NOT NULL DEFAULT TRUE;
