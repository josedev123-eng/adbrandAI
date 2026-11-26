-- Mejora "tokens reales en los planes": cada plan se define por cuántos anuncios al mes incluye, y su límite de
-- tokens sale del consumo real medido: con gemini-flash un anuncio con sus 4 opciones gasta ~1 200 tokens; se usa
-- 2 000 por anuncio para dejar margen a regenerar el texto y al kit de marca.
--   Gratis 5 · Básico 15 · Pro 40 · Premium 100 anuncios al mes.
ALTER TABLE plan ADD COLUMN anuncios_mes INTEGER;

UPDATE plan SET anuncios_mes = 15,  limite_tokens = 30000,
    descripcion = 'Para empezar: unos 15 anuncios con IA al mes (30 000 tokens) y tu kit de marca.'
WHERE precio = 29.90;

UPDATE plan SET anuncios_mes = 40,  limite_tokens = 80000,
    descripcion = 'Para crecer: unos 40 anuncios con IA al mes (80 000 tokens), retoques, video, calendario y reportes.'
WHERE precio = 59.90;

UPDATE plan SET anuncios_mes = 100, limite_tokens = 200000,
    descripcion = 'Para destacar: unos 100 anuncios con IA al mes (200 000 tokens), video con IA y atención preferente.'
WHERE precio = 99.90;

-- Plan gratuito (límite por defecto, usuario_id NULL): 5 anuncios = 10 000 tokens (no cambia).
UPDATE limite_tokens SET limite_mensual = 10000, actualizado = now() WHERE usuario_id IS NULL;
