package com.yisoft.backlog.usuario;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Crea el usuario inicial definido en la configuración la primera vez que arranca la API.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class UsuarioInicialRunner implements ApplicationRunner {

    private final UsuarioService usuarioService;
    private final UsuarioInicialProperties propiedades;

    @Override
    public void run(ApplicationArguments argumentos) {
        if (usuarioService.asegurarUsuarioInicial(propiedades.username(), propiedades.password())) {
            log.info("Usuario inicial '{}' creado", propiedades.username());
        }
    }
}
