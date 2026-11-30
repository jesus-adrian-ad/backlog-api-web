package com.yisoft.backlog.auth;

import com.yisoft.backlog.config.SesionProperties;
import com.yisoft.backlog.usuario.Usuario;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Emisión de access tokens JWT y de tokens de refresco opacos, de los que solo se persiste el hash.
 */
@Service
@RequiredArgsConstructor
class TokenService {

    private static final int BYTES_TOKEN_REFRESCO = 32;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final JwtEncoder jwtEncoder;
    private final SesionProperties propiedades;
    private final TokenRefrescoRepository tokenRefrescoRepository;
    private final Clock clock;

    String emitirAccessToken(Usuario usuario) {
        Instant ahora = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(propiedades.emisor())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(propiedades.duracionAccess()))
                .subject(usuario.getUsername())
                .claim("uid", usuario.getId())
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
    }

    String emitirTokenRefresco(Usuario usuario, boolean persistente) {
        byte[] bytes = new byte[BYTES_TOKEN_REFRESCO];
        ALEATORIO.nextBytes(bytes);
        String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiraEn = clock.instant().plus(propiedades.duracionRefresh());
        tokenRefrescoRepository.save(new TokenRefresco(usuario, hash(valor), persistente, expiraEn));
        return valor;
    }

    Duration duracionAccess() {
        return propiedades.duracionAccess();
    }

    String hash(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException excepcion) {
            throw new IllegalStateException("SHA-256 no está disponible en la JVM", excepcion);
        }
    }
}
