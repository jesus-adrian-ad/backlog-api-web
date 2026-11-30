package com.yisoft.backlog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Punto de entrada de la API del Gestor de Backlog.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class BacklogApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BacklogApiApplication.class, args);
    }
}
