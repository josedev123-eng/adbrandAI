-- HU 35: para que el dueño descubra los anuncios automáticos: la tarjeta "Nuevo" en Inicio y el aviso antes de cada
-- fecha grande. Aquí se guarda lo que ya cerró ("NUEVO", "NAVIDAD-2026"…), separado por comas, para no repetirlo.
ALTER TABLE preferencia_anuncio_auto ADD COLUMN avisos_cerrados TEXT NOT NULL DEFAULT '';
