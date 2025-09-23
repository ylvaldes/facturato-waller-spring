package com.ylvaldes.facturatowaller.config;

import com.ylvaldes.facturatowaller.service.DatabaseVersionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Listener que se ejecuta cuando la aplicación está lista para sincronizar
 * automáticamente la versión de la base de datos con la versión de la aplicación.
 * 
 * @author YasmaniLedesmaValdez
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(1000) // Ejecutar después de que Liquibase haya terminado
public class DatabaseVersioningListener implements ApplicationListener<ApplicationReadyEvent> {

    private final DatabaseVersionService databaseVersionService;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        log.info("🚀 Iniciando sincronización automática de versión de base de datos...");
        
        try {
            databaseVersionService.synchronizeDatabaseVersion();
            log.info("✅ Sincronización de versión de base de datos completada exitosamente");
        } catch (Exception e) {
            log.error("❌ Error durante la sincronización de versión de base de datos", e);
            // Dependiendo de la configuración, podríamos decidir si fallar el startup o continuar
            // Por ahora, registramos el error pero permitimos que la aplicación continúe
        }
    }
}
