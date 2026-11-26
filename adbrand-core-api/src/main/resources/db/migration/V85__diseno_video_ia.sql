-- HU 66: "Editar texto del video" con más opciones: un texto debajo del titular, poner o quitar el logo y el eslogan,
-- y el texto arriba o abajo. El cierre de marca queda siempre (con o sin logo/eslogan), así que con_marca ya no se usa.
ALTER TABLE video_ia ADD COLUMN texto VARCHAR(200);
ALTER TABLE video_ia ADD COLUMN con_logo BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE video_ia ADD COLUMN con_eslogan BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE video_ia ADD COLUMN posicion VARCHAR(10) NOT NULL DEFAULT 'ABAJO';
ALTER TABLE video_ia DROP COLUMN con_marca;
