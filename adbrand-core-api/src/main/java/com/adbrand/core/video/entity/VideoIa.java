package com.adbrand.core.video.entity;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// HU 66: un video con IA pedido a OpenRouter (tabla video_ia, V75).
@Entity
@Table(name = "video_ia")
public class VideoIa {

    public enum Estado { CREANDO, LISTO, FALLIDO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "contenido_id", nullable = false)
    private Long contenidoId;

    // El id del trabajo en OpenRouter (para preguntar en qué va y descargarlo).
    @Column(name = "trabajo_id", length = 100)
    private String trabajoId;

    @Column(nullable = false, length = 100)
    private String modelo;

    @Column(nullable = false, length = 20)
    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    private Estado estado;

    private Integer progreso;

    @Column(precision = 10, scale = 4)
    private BigDecimal costo;

    @Column(length = 300)
    private String error;

    // El MP4 final (con el titular y la marca). Solo se carga al descargarlo.
    @Basic(fetch = FetchType.LAZY)
    @Column(columnDefinition = "BYTEA")
    private byte[] video;

    // V84: la animación de la IA tal cual llegó (sin titular ni marca), para poder editar el video gratis.
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "video_original", columnDefinition = "BYTEA")
    private byte[] videoOriginal;

    // V84/V85: cómo va el texto encima del video: titular, texto de apoyo, logo, eslogan y si va arriba o abajo.
    @Column(length = 150)
    private String titular;

    @Column(length = 200)
    private String texto;

    @Column(name = "con_logo", nullable = false)
    private boolean conLogo = true;

    @Column(name = "con_eslogan", nullable = false)
    private boolean conEslogan = true;

    @Column(nullable = false, length = 10)
    private String posicion = "ABAJO";

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    public static VideoIa nuevo(Long usuarioId, Long contenidoId, String modelo) {
        VideoIa video = new VideoIa();
        video.usuarioId = usuarioId;
        video.contenidoId = contenidoId;
        video.modelo = modelo;
        video.estado = Estado.CREANDO;
        return video;
    }

    public void listo(byte[] mp4, BigDecimal costoFinal) {
        estado = Estado.LISTO;
        video = mp4;
        costo = costoFinal;
        progreso = 100;
        fechaFin = LocalDateTime.now();
    }

    // Guarda también la animación original de la IA y el titular que se le puso.
    public void listo(byte[] mp4, BigDecimal costoFinal, byte[] original, String titularPuesto) {
        listo(mp4, costoFinal);
        videoOriginal = original;
        titular = titularPuesto;
    }

    // El mismo video con otro texto, logo, eslogan o posición (no se vuelve a pedir a la IA).
    public void editado(byte[] mp4, String nuevoTitular, String nuevoTexto, boolean nuevoConLogo,
                        boolean nuevoConEslogan, String nuevaPosicion) {
        video = mp4;
        titular = nuevoTitular;
        texto = nuevoTexto;
        conLogo = nuevoConLogo;
        conEslogan = nuevoConEslogan;
        posicion = nuevaPosicion;
    }

    public void fallido(String motivo, BigDecimal costoFinal) {
        estado = Estado.FALLIDO;
        error = motivo == null ? "No se pudo crear el video." : motivo.substring(0, Math.min(300, motivo.length()));
        costo = costoFinal;
        fechaFin = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public Long getContenidoId() { return contenidoId; }
    public String getTrabajoId() { return trabajoId; }
    public void setTrabajoId(String trabajoId) { this.trabajoId = trabajoId; }
    public String getModelo() { return modelo; }
    public Estado getEstado() { return estado; }
    public Integer getProgreso() { return progreso; }
    public void setProgreso(Integer progreso) { this.progreso = progreso; }
    public BigDecimal getCosto() { return costo; }
    public String getError() { return error; }
    public byte[] getVideo() { return video; }
    public byte[] getVideoOriginal() { return videoOriginal; }
    public void setVideoOriginal(byte[] videoOriginal) { this.videoOriginal = videoOriginal; }
    public String getTitular() { return titular; }
    public String getTexto() { return texto; }
    public boolean isConLogo() { return conLogo; }
    public boolean isConEslogan() { return conEslogan; }
    public String getPosicion() { return posicion; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaFin() { return fechaFin; }
}
