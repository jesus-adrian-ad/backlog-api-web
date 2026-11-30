package com.yisoft.backlog.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a datos de tokens de refresco.
 */
interface TokenRefrescoRepository extends JpaRepository<TokenRefresco, Long> {

    Optional<TokenRefresco> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update TokenRefresco t set t.revocado = true where t.usuario.id = :usuarioId and t.revocado = false")
    int revocarVigentesDelUsuario(@Param("usuarioId") Long usuarioId);
}
