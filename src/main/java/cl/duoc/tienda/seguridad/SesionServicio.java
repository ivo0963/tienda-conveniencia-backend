package cl.duoc.tienda.seguridad;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.tienda.excepcion.NoAutorizadoException;
import cl.duoc.tienda.modelo.TokenRefresco;
import cl.duoc.tienda.modelo.Usuario;
import cl.duoc.tienda.repositorio.TokenRefrescoRepositorio;
import io.jsonwebtoken.JwtException;

/**
 * Ciclo de vida de los tokens de refresco guardados en la base de datos.
 * <ul>
 *   <li>emitir: crea un token nuevo y guarda su jti (login, registro y cada renovación).</li>
 *   <li>rotar: valida el token recibido, lo revoca y devuelve el usuario para emitirle uno nuevo.
 *       Así cada token de refresco se puede usar una sola vez.</li>
 *   <li>revocar: invalida el token al cerrar sesión; aunque alguien lo haya copiado, ya no sirve.</li>
 * </ul>
 */
@Service
@Transactional
public class SesionServicio {

    private final JwtServicio jwt;
    private final TokenRefrescoRepositorio tokens;

    public SesionServicio(JwtServicio jwt, TokenRefrescoRepositorio tokens) {
        this.jwt = jwt;
        this.tokens = tokens;
    }

    public String emitirRefresco(Usuario usuario) {
        Instant ahora = Instant.now();
        tokens.deleteByUsuarioIdAndExpiraBefore(usuario.getId(), ahora);
        String jti = UUID.randomUUID().toString();
        tokens.save(new TokenRefresco(jti, usuario, ahora.plus(jwt.getDuracionRefresco())));
        return jwt.generarRefresco(usuario, jti);
    }

    /** Valida y revoca el token de refresco. Lanza NoAutorizadoException si no sirve. */
    public Usuario rotar(String tokenRefresco) {
        JwtServicio.DatosRefresco datos;
        try {
            datos = jwt.validarRefresco(tokenRefresco);
        } catch (JwtException | IllegalArgumentException e) {
            throw new NoAutorizadoException("La sesión expiró. Inicia sesión nuevamente.");
        }
        TokenRefresco guardado = tokens.findByJti(datos.jti())
                .filter(t -> t.getUsuario().getId().equals(datos.usuarioId()))
                .filter(t -> t.esValido(Instant.now()))
                .orElseThrow(() -> new NoAutorizadoException("La sesión fue cerrada. Inicia sesión nuevamente."));
        guardado.revocar();

        Usuario usuario = guardado.getUsuario();
        if (!usuario.estaActivo()) {
            throw new NoAutorizadoException("La cuenta no existe o está inactiva.");
        }
        return usuario;
    }

    /** Revoca el token si es válido; si no lo es, no hay nada que cerrar. */
    public void revocar(String tokenRefresco) {
        if (tokenRefresco == null || tokenRefresco.isBlank()) {
            return;
        }
        try {
            String jti = jwt.validarRefresco(tokenRefresco).jti();
            tokens.findByJti(jti).ifPresent(TokenRefresco::revocar);
        } catch (JwtException | IllegalArgumentException e) {
            // Token vencido o alterado: ya no permite renovar la sesión.
        }
    }
}
