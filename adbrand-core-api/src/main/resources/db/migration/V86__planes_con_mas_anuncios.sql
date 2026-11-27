-- Planes con más anuncios al mes. Con Gemini (flash-lite) un anuncio con sus 4 opciones gasta ~2 000 tokens, pero
-- con 5 anuncios gratis el plan se acababa en una sola demostración. Se triplica lo que incluye cada plan (mismo
-- precio), así se puede probar y usar con calma.
--   Gratis 15 · Básico 50 · Pro 150 · Premium 400 anuncios al mes (2 000 tokens por anuncio).
UPDATE plan SET anuncios_mes = 50,  limite_tokens = 100000,
    descripcion = 'Para empezar: unos 50 anuncios con IA al mes (100 000 tokens) y tu kit de marca.'
WHERE precio = 29.90;

UPDATE plan SET anuncios_mes = 150, limite_tokens = 300000,
    descripcion = 'Para crecer: unos 150 anuncios con IA al mes (300 000 tokens), retoques, video, calendario y reportes.'
WHERE precio = 59.90;

UPDATE plan SET anuncios_mes = 400, limite_tokens = 800000,
    descripcion = 'Para destacar: unos 400 anuncios con IA al mes (800 000 tokens), video con IA y atención preferente.'
WHERE precio = 99.90;

-- Plan gratuito (límite por defecto, usuario_id NULL): 15 anuncios = 30 000 tokens.
UPDATE limite_tokens SET limite_mensual = 30000, actualizado = now() WHERE usuario_id IS NULL;
