package com.ylvaldes.facturatowaller.config;

import com.ylvaldes.facturatowaller.service.DatabaseVersionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Listener que se ejecuta al iniciar la aplicación para sincronizar
 * automáticamente la versión de la base de datos con la versión de la aplicación.
 * 
 * @author YasmaniLedesmaValdez
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(1000) // Ejecutar después de que la aplicación esté completamente inicializada
public class DatabaseVersionStartupListener implements ApplicationListener<ApplicationReadyEvent> {

    private final DatabaseVersionService databaseVersionService;

    @Value("${app.database.auto-versioning.check-on-startup:true}")
    private boolean checkOnStartup;

    @Value("${app.database.auto-versioning.fail-on-version-mismatch:false}")
    private boolean failOnVersionMismatch;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (!checkOnStartup) {
            log.info("🔒 Verificación de versión de BD al inicio deshabilitada");
            return;
        }

        log.info("🚀 Iniciando verificación automática de versión de base de datos...");
        
        try {
            // Obtener información actual de versiones
            var versionInfo = databaseVersionService.getVersionInfo();
            
            log.info("📊 Estado de versiones:");
            log.info("   - Aplicación: {}", versionInfo.getApplicationVersion());
            log.info("   - Base de datos: {}", versionInfo.getDatabaseVersion());
            log.info("   - Sincronizadas: {}", versionInfo.isVersionsSynchronized());
            log.info("   - Auto-versionado: {}", versionInfo.isAutoVersioningEnabled());
            log.info("   - Rollback permitido: {}", versionInfo.isRollbackAllowed());

            if (!versionInfo.isVersionsSynchronized()) {
                log.warn("⚠️ Versiones no sincronizadas - iniciando sincronización automática...");
                
                if (failOnVersionMismatch) {
                    String errorMsg = String.format(
                        "Mismatch de versiones detectado: App=%s, BD=%s. " +
                        "La aplicación está configurada para fallar en este caso (fail-on-version-mismatch=true)",
                        versionInfo.getApplicationVersion(), versionInfo.getDatabaseVersion());
                    
                    log.error("❌ {}", errorMsg);
                    throw new IllegalStateException(errorMsg);
                }
                
                // Ejecutar sincronización
                databaseVersionService.synchronizeDatabaseVersion();
                
                // Verificar que la sincronización fue exitosa
                var updatedVersionInfo = databaseVersionService.getVersionInfo();
                if (updatedVersionInfo.isVersionsSynchronized()) {
                    log.info("✅ Sincronización de versiones completada exitosamente");
                    log.info("   - Nueva versión de BD: {}", updatedVersionInfo.getDatabaseVersion());
                } else {
                    log.error("❌ Error: La sincronización no se completó correctamente");
                    if (failOnVersionMismatch) {
                        throw new IllegalStateException("Sincronización de versiones falló");
                    }
                }
            } else {
                log.info("✅ Versiones ya sincronizadas - no se requiere acción");
            }

        } catch (Exception e) {
            log.error("❌ Error durante la verificación de versión de BD", e);
            
            if (failOnVersionMismatch) {
                log.error("💥 Deteniendo aplicación debido a error en sincronización de versiones");
                throw new RuntimeException("Error crítico en sincronización de versiones de BD", e);
            } else {
                log.warn("⚠️ Continuando con la aplicación a pesar del error en sincronización");
            }
        }
        
        log.info("🏁 Verificación de versión de base de datos completada");
    }
}
