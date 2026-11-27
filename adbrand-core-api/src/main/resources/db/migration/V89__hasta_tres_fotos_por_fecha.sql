-- HU 35: el producto de una fecha puede llevar hasta 3 fotos. "foto" sigue siendo la principal y aquí van las otras
-- (JSON con una lista de data URL). Cada opción del anuncio automático usa una foto distinta.
ALTER TABLE producto_auto ADD COLUMN fotos_extra TEXT;
