package com.gestion.turnos.configs;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita la ejecución de tareas programadas (@Scheduled) en el contexto de
 * Spring Boot.
 * Se declara en una clase de configuración independiente para facilitar las
 * pruebas aisladas.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}