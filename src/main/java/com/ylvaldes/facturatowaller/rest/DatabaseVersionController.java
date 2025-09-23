package com.ylvaldes.facturatowaller.rest;

import com.ylvaldes.facturatowaller.service.DatabaseVersionInfo;
import com.ylvaldes.facturatowaller.service.DatabaseVersionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST para gestionar y monitorear el versionado automático de la base de datos
 * 
 * @author YasmaniLedesmaValdez
 */
@Slf4j
@RestController
@RequestMapping("/database/version")
@RequiredArgsConstructor
@Tag(name = "Database Version", description = "Gestión y monitoreo del versionado automático de base de datos")
public class DatabaseVersionController {

    private final DatabaseVersionService databaseVersionService;

    @GetMapping("/info")
    @Operation(
        summary = "Obtener información de versionado",
        description = "Obtiene información detallada sobre el estado actual del versionado de la base de datos"
    )
    @ApiResponse(responseCode = "200", description = "Información de versionado obtenida exitosamente")
    public ResponseEntity<DatabaseVersionInfo> getVersionInfo() {
        log.info("📊 Solicitando información de versionado de base de datos");
        
        try {
            DatabaseVersionInfo versionInfo = databaseVersionService.getVersionInfo();
            return ResponseEntity.ok(versionInfo);
        } catch (Exception e) {
            log.error("❌ Error obteniendo información de versionado", e);
            return ResponseEntity.internalServerError()
                    .body(DatabaseVersionInfo.builder()
                            .applicationVersion("ERROR")
                            .databaseVersion("ERROR")
                            .versionsSynchronized(false)
                            .statusMessage("Error obteniendo información: " + e.getMessage())
                            .build());
        }
    }

    @PostMapping("/sync")
    @Operation(
        summary = "Sincronizar versión manualmente",
        description = "Ejecuta manualmente la sincronización de la versión de base de datos con la versión de la aplicación"
    )
    @ApiResponse(responseCode = "200", description = "Sincronización ejecutada exitosamente")
    @ApiResponse(responseCode = "500", description = "Error durante la sincronización")
    public ResponseEntity<String> synchronizeVersion() {
        log.info("🔄 Iniciando sincronización manual de versión de base de datos");
        
        try {
            databaseVersionService.synchronizeDatabaseVersion();
            return ResponseEntity.ok("✅ Sincronización de versión completada exitosamente");
        } catch (Exception e) {
            log.error("❌ Error durante sincronización manual", e);
            return ResponseEntity.internalServerError()
                    .body("❌ Error durante la sincronización: " + e.getMessage());
        }
    }

    @GetMapping("/health")
    @Operation(
        summary = "Verificar salud del versionado",
        description = "Endpoint de health check específico para el sistema de versionado automático"
    )
    @ApiResponse(responseCode = "200", description = "Sistema de versionado funcionando correctamente")
    @ApiResponse(responseCode = "503", description = "Problema con el sistema de versionado")
    public ResponseEntity<String> healthCheck() {
        try {
            DatabaseVersionInfo info = databaseVersionService.getVersionInfo();
            
            if (info.isVersionsSynchronized()) {
                return ResponseEntity.ok("✅ Sistema de versionado funcionando correctamente - Versiones sincronizadas");
            } else {
                return ResponseEntity.status(503)
                        .body("⚠️ Versiones no sincronizadas - App: " + info.getApplicationVersion() + 
                              ", DB: " + info.getDatabaseVersion());
            }
        } catch (Exception e) {
            log.error("❌ Error en health check de versionado", e);
            return ResponseEntity.status(503)
                    .body("❌ Error en sistema de versionado: " + e.getMessage());
        }
    }
}
