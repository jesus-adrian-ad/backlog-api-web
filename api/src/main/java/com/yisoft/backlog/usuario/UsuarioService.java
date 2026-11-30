package com.yisoft.backlog.usuario;

import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de usuarios: consulta del usuario autenticado y alta del usuario inicial.
 */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerActual(String username) {
        return usuarioRepository.findByUsername(username)
                .map(usuarioMapper::aResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario de la sesión ya no existe"));
    }

    @Transactional
    public boolean asegurarUsuarioInicial(String username, String password) {
        if (usuarioRepository.existsByUsername(username)) {
            return false;
        }
        usuarioRepository.save(new Usuario(username, passwordEncoder.encode(password)));
        return true;
    }
}
