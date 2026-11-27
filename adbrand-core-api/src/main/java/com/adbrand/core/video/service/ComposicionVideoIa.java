package com.adbrand.core.video.service;

import com.adbrand.core.contenido.service.VideoAnuncioService;
import com.adbrand.core.contenido.service.VideoAnuncioService.Guion;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.jcodec.api.FrameGrab;
import org.jcodec.api.awt.AWTSequenceEncoder;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.Picture;
import org.jcodec.scale.AWTUtil;

// HU 66: al video que hizo la IA (la foto del anuncio en movimiento) se le pone encima el titular del anuncio
// (la IA nunca escribe el texto, así no sale mal escrito) y al final 3 segundos con la marca: logo, nombre, eslogan y
// "Pide por WhatsApp", igual que el video de plantilla. Queda vertical de 720 x 1280.
public final class ComposicionVideoIa {

    static final int ANCHO = 720;
    static final int ALTO = 1280;
    static final double SEGUNDOS_MARCA = 3.0;

    private ComposicionVideoIa() {
    }

    // Lo que el dueño elige en "Editar texto del video". titular y texto pueden ir vacíos (sin texto encima).
    public record Diseno(String titular, String texto, boolean conLogo, boolean conEslogan, boolean arriba) {
        // Como sale el video la primera vez: el titular del anuncio abajo, con logo y eslogan.
        public static Diseno de(Guion guion) {
            return new Diseno(guion.frase(), null, true, true, false);
        }
    }

    public static byte[] componer(byte[] videoIa, Guion guion) {
        return componer(videoIa, guion, Diseno.de(guion));
    }

    public static byte[] componer(byte[] videoIa, Guion guion, Diseno diseno) {
        File entrada = null;
        File salida = null;
        try {
            entrada = File.createTempFile("adbrand-ia-", ".mp4");
            Files.write(entrada.toPath(), videoIa);
            salida = File.createTempFile("adbrand-ia-final-", ".mp4");

            FrameGrab lector = FrameGrab.createFrameGrab(NIOUtils.readableChannel(entrada));
            var meta = lector.getVideoTrack().getMeta();
            int fps = 24;
            if (meta != null && meta.getTotalFrames() > 0 && meta.getTotalDuration() > 0) {
                fps = (int) Math.max(12, Math.min(60, Math.round(meta.getTotalFrames() / meta.getTotalDuration())));
            }

            AWTSequenceEncoder codificador = AWTSequenceEncoder.createSequenceEncoder(salida, fps);
            Picture cuadro;
            int numero = 0;
            while ((cuadro = lector.getNativeFrame()) != null) {
                BufferedImage original = AWTUtil.toBufferedImage(cuadro);
                codificador.encodeImage(conTitular(original, guion, diseno, numero / (double) fps));
                numero++;
            }
            // Cierre de marca (con o sin logo y eslogan, según lo que eligió el dueño).
            Guion cierre = diseno.conEslogan() ? guion : new Guion(guion.imagen(), guion.frase(), guion.nombre(), null,
                    guion.logo(), guion.colorMarca(), guion.whatsapp());
            int cuadrosMarca = (int) (SEGUNDOS_MARCA * fps);
            for (int i = 0; i < cuadrosMarca; i++) {
                codificador.encodeImage(VideoAnuncioService.cuadroMarca(cierre, i / (double) fps, diseno.conLogo()));
            }
            codificador.finish();
            return Files.readAllBytes(salida.toPath());
        } catch (IOException | RuntimeException | org.jcodec.api.JCodecException ex) {
            // Si no se puede abrir el video de la IA (un formato que JCodec no lee), se entrega tal cual.
            return videoIa;
        } finally {
            if (entrada != null) {
                entrada.delete();
            }
            if (salida != null) {
                salida.delete();
            }
        }
    }

    // La imagen con la que arranca el video, ya en vertical (720 x 1280): la foto entera al centro y, detrás, la misma
    // foto ampliada y desenfocada. Antes se mandaba cuadrada y la IA rellenaba arriba y abajo con negro.
    public static String fotoVertical(String dataUrl) {
        try {
            String base64 = dataUrl.substring(dataUrl.indexOf("base64,") + 7);
            BufferedImage foto = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(
                    java.util.Base64.getDecoder().decode(base64)));
            if (foto == null) {
                return dataUrl;
            }
            BufferedImage lienzo = new BufferedImage(ANCHO, ALTO, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = lienzo.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            // Fondo: la foto en miniatura y ampliada (queda desenfocada) y un poco más oscura.
            BufferedImage chica = new BufferedImage(18, 32, BufferedImage.TYPE_INT_RGB);
            Graphics2D gc = chica.createGraphics();
            gc.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double cubre = Math.max(18.0 / foto.getWidth(), 32.0 / foto.getHeight());
            int cw = (int) Math.ceil(foto.getWidth() * cubre);
            int ch = (int) Math.ceil(foto.getHeight() * cubre);
            gc.drawImage(foto, (18 - cw) / 2, (32 - ch) / 2, cw, ch, null);
            gc.dispose();
            g.drawImage(chica, 0, 0, ANCHO, ALTO, null);
            g.setColor(new Color(0, 0, 0, 70));
            g.fillRect(0, 0, ANCHO, ALTO);
            // Encima, la foto entera al ancho del video.
            double escala = ANCHO / (double) foto.getWidth();
            int h = (int) Math.round(foto.getHeight() * escala);
            g.drawImage(foto, 0, (ALTO - h) / 2, ANCHO, h, null);
            g.dispose();
            java.io.ByteArrayOutputStream salida = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(lienzo, "jpg", salida);
            return "data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(salida.toByteArray());
        } catch (IOException | RuntimeException ex) {
            return dataUrl;
        }
    }

    // Un cuadro de la IA, llevado a 720 x 1280 (recortado al centro si no es 9:16), con el titular y el texto que
    // aparecen suave (abajo o arriba) y el logo chico en la esquina contraria.
    static BufferedImage conTitular(BufferedImage original, Guion guion, Diseno diseno, double t) {
        BufferedImage lienzo = new BufferedImage(ANCHO, ALTO, BufferedImage.TYPE_3BYTE_BGR);
        Graphics2D g = lienzo.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double escala = Math.max(ANCHO / (double) original.getWidth(), ALTO / (double) original.getHeight());
        int w = (int) Math.ceil(original.getWidth() * escala);
        int h = (int) Math.ceil(original.getHeight() * escala);
        g.drawImage(original, (ANCHO - w) / 2, (ALTO - h) / 2, w, h, null);

        Font fuenteTitular = new Font(Font.SANS_SERIF, Font.BOLD, 50);
        Font fuenteTexto = new Font(Font.SANS_SERIF, Font.PLAIN, 34);
        List<String> titular = vacio(diseno.titular()) ? List.of()
                : partir(diseno.titular(), g.getFontMetrics(fuenteTitular), ANCHO - 100);
        List<String> texto = vacio(diseno.texto()) ? List.of()
                : partir(diseno.texto(), g.getFontMetrics(fuenteTexto), ANCHO - 100);

        if (!titular.isEmpty() || !texto.isEmpty()) {
            // Sombra suave detrás del texto para que se lea sobre cualquier foto.
            if (diseno.arriba()) {
                g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 190), 0, ALTO * 0.45f, new Color(0, 0, 0, 0)));
                g.fillRect(0, 0, ANCHO, (int) (ALTO * 0.45));
            } else {
                g.setPaint(new GradientPaint(0, ALTO * 0.55f, new Color(0, 0, 0, 0), 0, ALTO, new Color(0, 0, 0, 190)));
                g.fillRect(0, (int) (ALTO * 0.55), ANCHO, (int) (ALTO * 0.45));
            }
            double aparicion = Math.min(1.0, Math.max(0.0, (t - 0.6) / 0.8));
            if (aparicion > 0) {
                int alto = titular.size() * 62 + (texto.isEmpty() ? 0 : 16 + texto.size() * 44);
                int desliz = (int) ((1 - aparicion) * 50);
                int y = diseno.arriba() ? 150 - desliz : ALTO - 150 - alto + 50 + desliz;
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) aparicion));
                g.setColor(Color.WHITE);
                g.setFont(fuenteTitular);
                for (String linea : titular) {
                    g.drawString(linea, 50, y);
                    y += 62;
                }
                if (!texto.isEmpty()) {
                    y += titular.isEmpty() ? 0 : 4;
                    g.setFont(fuenteTexto);
                    for (String linea : texto) {
                        g.drawString(linea, 50, y);
                        y += 44;
                    }
                }
                g.setColor(guion.colorMarca());
                g.fillRoundRect(50, y - 24, 120, 10, 10, 10);
                g.setComposite(AlphaComposite.SrcOver);
            }
        }

        if (diseno.conLogo() && guion.logo() != null) {
            // El logo chico en la esquina contraria al texto.
            int tamano = 110;
            int x = ANCHO - tamano - 36;
            int y = diseno.arriba() ? ALTO - tamano - 60 : 60;
            g.setColor(Color.WHITE);
            g.fillOval(x - 6, y - 6, tamano + 12, tamano + 12);
            g.setClip(new java.awt.geom.Ellipse2D.Double(x, y, tamano, tamano));
            g.drawImage(guion.logo(), x, y, tamano, tamano, null);
            g.setClip(null);
        }
        g.dispose();
        return lienzo;
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static List<String> partir(String texto, FontMetrics medidas, int anchoMaximo) {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.trim().split("\\s+")) {
            String prueba = actual.isEmpty() ? palabra : actual + " " + palabra;
            if (medidas.stringWidth(prueba) > anchoMaximo && !actual.isEmpty()) {
                lineas.add(actual.toString());
                actual = new StringBuilder(palabra);
            } else {
                actual = new StringBuilder(prueba);
            }
        }
        if (!actual.isEmpty()) {
            lineas.add(actual.toString());
        }
        return lineas.size() > 3 ? lineas.subList(0, 3) : lineas;
    }
}
