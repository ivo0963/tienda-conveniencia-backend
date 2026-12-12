package cl.duoc.tienda.modelo;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Token de refresco emitido por el servidor. Solo se guarda su identificador (jti), nunca el JWT completo.
 * Un token de refresco sirve únicamente si su fila existe y no está revocada: al cerrar sesión o al
 * renovarlo (rotación) se marca como revocado y deja de funcionar aunque su firma y su fecha sigan siendo válidas.
 */
@Entity
@Table(name = "token_refresco")
public class TokenRefresco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Claim "jti" del JWT (UUID). */
    @Column(nullable = false, unique = true, length = 36)
    private String jti;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private Instant expira;

    @Column(nullable = false)
    private boolean revocado;

    protected TokenRefresco() {
    }

    public TokenRefresco(String jti, Usuario usuario, Instant expira) {
        this.jti = jti;
        this.usuario = usuario;
        this.expira = expira;
    }

    public boolean esValido(Instant ahora) {
        return !revocado && expira.isAfter(ahora);
    }

    public void revocar() {
        this.revocado = true;
    }

    public Long getId() {
        return id;
    }

    public String getJti() {
        return jti;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Instant getExpira() {
        return expira;
    }

    public boolean isRevocado() {
        return revocado;
    }
}
