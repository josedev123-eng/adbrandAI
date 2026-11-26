-- HU 10 (anuncio por red): en la misma llamada a la IA se escribe la versión del anuncio para las otras redes
-- (JSON {"FACEBOOK": "...", "WHATSAPP": "..."}). Así, en "Listo para publicar" se cambia de red sin gastar tokens.
-- La red elegida al crear sigue siendo la principal (calendario y métricas). Null en los anuncios anteriores.
ALTER TABLE opcion_anuncio ADD COLUMN textos_red TEXT;
ALTER TABLE contenido ADD COLUMN textos_red TEXT;
