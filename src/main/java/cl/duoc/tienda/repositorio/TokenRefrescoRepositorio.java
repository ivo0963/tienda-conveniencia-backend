package cl.duoc.tienda.repositorio;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.tienda.modelo.TokenRefresco;

public interface TokenRefrescoRepositorio extends JpaRepository<TokenRefresco, Long> {

    @EntityGraph(attributePaths = "usuario")
    Optional<TokenRefresco> findByJti(String jti);

    List<TokenRefresco> findByUsuarioIdAndRevocadoFalse(Long usuarioId);

    /** Limpieza: los tokens vencidos ya no sirven y no hace falta conservarlos. */
    void deleteByUsuarioIdAndExpiraBefore(Long usuarioId, Instant fecha);

    void deleteByUsuarioId(Long usuarioId);
}
