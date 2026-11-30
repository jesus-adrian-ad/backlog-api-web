package com.yisoft.backlog.auth;

import com.yisoft.backlog.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Token de refresco emitido a un usuario. Solo se guarda su hash SHA-256; cada uso lo revoca y emite uno nuevo.
 */
@Entity
@Table(name = "token_refresco")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TokenRefresco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private boolean persistente;

    @Column(nullable = false)
    private boolean revocado;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    TokenRefresco(Usuario usuario, String tokenHash, boolean persistente, Instant expiraEn) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.persistente = persistente;
        this.expiraEn = expiraEn;
    }

    boolean expiro(Instant ahora) {
        return !ahora.isBefore(expiraEn);
    }

    void revocar() {
        this.revocado = true;
    }
}
