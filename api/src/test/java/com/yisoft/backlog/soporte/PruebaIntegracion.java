package com.yisoft.backlog.soporte;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base de las pruebas de integración: un solo PostgreSQL para toda la corrida y un contexto de Spring compartido.
 */
@SpringBootTest(properties = {
        "backlog.sesion.secreto-jwt=dGVzdC1zZWNyZXRvLWRlLTMyLWJ5dGVzLXBhcmEtaHMyNTYtb2s=",
        "backlog.sesion.cookie-segura=false",
        "backlog.cors.origenes-permitidos=http://localhost:8081",
        "backlog.usuario-inicial.username=adrian",
        "backlog.usuario-inicial.password=contrasena-de-prueba"
})
@AutoConfigureMockMvc
public abstract class PruebaIntegracion {

    protected static final String PASSWORD = "contrasena-de-prueba";

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    static {
        POSTGRES.start();
    }
}
