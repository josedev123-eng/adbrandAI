package com.adbrand.core.imagen.service;

import com.adbrand.core.imagen.dto.ImagenGenerada;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import javax.imageio.ImageIO;

// Crear anuncio con varias fotos: se juntan en una sola imagen cuadrada (todas se ven en cada una de las 4 opciones,
// y cada opción le pone su propio estilo). 2 fotos: lado a lado; 3 fotos: una grande a la izquierda y dos a la derecha.
public final class CollageFotos {

    static final int LADO = 1080;
    static final int ESPACIO = 8;

    private CollageFotos() {
    }

    public static ImagenGenerada armar(List<ImagenGenerada> fotos) {
        if (fotos.size() == 1) {
            return fotos.get(0);
        }
        try {
            List<BufferedImage> imagenes = new java.util.ArrayList<>();
            for (ImagenGenerada foto : fotos) {
                BufferedImage leida = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(foto.base64())));
                if (leida != null) {
                    imagenes.add(leida);
                }
            }
            if (imagenes.size() < 2) {
                return fotos.get(0);
            }
            BufferedImage lienzo = new BufferedImage(LADO, LADO, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = lienzo.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, LADO, LADO);
            int mitad = (LADO - ESPACIO) / 2;
            dibujar(g, imagenes.get(0), 0, 0, mitad, LADO);
            if (imagenes.size() == 2) {
                dibujar(g, imagenes.get(1), mitad + ESPACIO, 0, LADO - mitad - ESPACIO, LADO);
            } else {
                dibujar(g, imagenes.get(1), mitad + ESPACIO, 0, LADO - mitad - ESPACIO, mitad);
                dibujar(g, imagenes.get(2), mitad + ESPACIO, mitad + ESPACIO, LADO - mitad - ESPACIO, LADO - mitad - ESPACIO);
            }
            g.dispose();
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            ImageIO.write(lienzo, "jpg", salida);
            return new ImagenGenerada("image/jpeg", Base64.getEncoder().encodeToString(salida.toByteArray()), "foto", false);
        } catch (IOException | IllegalArgumentException ex) {
            return fotos.get(0);
        }
    }

    // La foto cubre su espacio recortando lo que sobra al centro (sin deformarla).
    static void dibujar(Graphics2D g, BufferedImage foto, int x, int y, int ancho, int alto) {
        double escala = Math.max(ancho / (double) foto.getWidth(), alto / (double) foto.getHeight());
        int w = (int) Math.ceil(foto.getWidth() * escala);
        int h = (int) Math.ceil(foto.getHeight() * escala);
        Graphics2D recorte = (Graphics2D) g.create(x, y, ancho, alto);
        recorte.drawImage(foto, (ancho - w) / 2, (alto - h) / 2, w, h, null);
        recorte.dispose();
    }
}
