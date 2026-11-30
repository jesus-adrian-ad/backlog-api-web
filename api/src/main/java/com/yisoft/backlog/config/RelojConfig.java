package com.yisoft.backlog.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Expone el reloj de la aplicación en la zona horaria configurada, para que fechas como "vencido hoy"
 * se calculen con el día local y el reloj sea inyectable en pruebas.
 */
@Configuration
public class RelojConfig {

    @Bean
    public Clock clock(@Value("${backlog.zona-horaria}") ZoneId zonaHoraria) {
        return Clock.system(zonaHoraria);
    }
}
