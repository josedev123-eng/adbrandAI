package com.adbrand.core.brandkit.repository;

import com.adbrand.core.brandkit.entity.KitMarca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// Repository: guarda y consulta kits de marca.
public interface KitMarcaRepository extends JpaRepository<KitMarca, Long> {
    List<KitMarca> findByUsuarioId(Long usuarioId);

    // Respaldo: el kit editado más reciente (así se elegía antes de la V77).
    Optional<KitMarca> findFirstByUsuarioIdOrderByFechaActualizacionDescIdDesc(Long usuarioId);

    Optional<KitMarca> findFirstByUsuarioIdAndActivoTrue(Long usuarioId);

    // Kit activo (V77): el que usan los anuncios, la imagen final, el video, el afiche y el avatar. Es el único
    // lugar que decide qué kit usar. Si por algún motivo la cuenta no tiene uno marcado, se usa el más reciente.
    default Optional<KitMarca> kitActivo(Long usuarioId) {
        return findFirstByUsuarioIdAndActivoTrue(usuarioId)
                .or(() -> findFirstByUsuarioIdOrderByFechaActualizacionDescIdDesc(usuarioId));
    }

    // Antes de activar otro kit: ninguno queda activo (en la misma transacción), por el índice único de la V77.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update KitMarca k set k.activo = false where k.usuarioId = :usuarioId and k.activo = true")
    int desactivarTodos(@Param("usuarioId") Long usuarioId);
}
