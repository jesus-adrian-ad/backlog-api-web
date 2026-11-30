package com.yisoft.backlog.auth;

import com.yisoft.backlog.config.SesionProperties;
import com.yisoft.backlog.usuario.Usuario;
import com.yisoft.backlog.usuario.UsuarioRepository;
import java.time.Clock;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Casos de uso de sesión: inicio con credenciales, renovación con rotación del token de refresco
 * (si se reutiliza uno ya revocado se revocan todos los del usuario) y cierre de sesión.
 */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final TokenRefrescoRepository tokenRefrescoRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String hashSenuelo;

    AuthService(UsuarioRepository usuarioRepository, TokenRefrescoRepository tokenRefrescoRepository,
            TokenService tokenService, PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRefrescoRepository = tokenRefrescoRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.hashSenuelo = passwordEncoder.encode("contrasena-senuelo-para-tiempo-constante");
    }

    @Transactional
    public SesionEmitida iniciarSesion(String username, String password, boolean recordar) {
        Optional<Usuario> usuario = usuarioRepository.findByUsername(username);
        String hashAComparar = usuario.map(Usuario::getPasswordHash).orElse(hashSenuelo);
        boolean coincide = passwordEncoder.matches(password, hashAComparar);
        if (usuario.isEmpty() || !coincide) {
            throw new CredencialesInvalidasException();
        }
        return emitir(usuario.get(), recordar);
    }

    @Transactional(noRollbackFor = TokenRefrescoInvalidoException.class)
    public SesionEmitida refrescar(String tokenRefresco) {
        TokenRefresco actual = buscar(tokenRefresco);
        if (actual.isRevocado()) {
            tokenRefrescoRepository.revocarVigentesDelUsuario(actual.getUsuario().getId());
            throw new TokenRefrescoInvalidoException();
        }
        if (actual.expiro(clock.instant())) {
            throw new TokenRefrescoInvalidoException();
        }
        actual.revocar();
        return emitir(actual.getUsuario(), actual.isPersistente());
    }

    @Transactional
    public void cerrarSesion(String tokenRefresco) {
        if (!StringUtils.hasText(tokenRefresco)) {
            return;
        }
        tokenRefrescoRepository.findByTokenHash(tokenService.hash(tokenRefresco)).ifPresent(TokenRefresco::revocar);
    }

    private TokenRefresco buscar(String tokenRefresco) {
        if (!StringUtils.hasText(tokenRefresco)) {
            throw new TokenRefrescoInvalidoException();
        }
        return tokenRefrescoRepository.findByTokenHash(tokenService.hash(tokenRefresco))
                .orElseThrow(TokenRefrescoInvalidoException::new);
    }

    private SesionEmitida emitir(Usuario usuario, boolean persistente) {
        return new SesionEmitida(
                tokenService.emitirAccessToken(usuario),
                tokenService.duracionAccess(),
                tokenService.emitirTokenRefresco(usuario, persistente),
                persistente);
    }
}
