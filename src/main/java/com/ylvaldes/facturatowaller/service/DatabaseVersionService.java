package com.ylvaldes.facturatowaller.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Servicio para gestionar el versionado automático de la base de datos
 * mediante Liquibase basado en la versión de la aplicación.
 * 
 * @author YasmaniLedesmaValdez
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DatabaseVersionService {

    private final DataSource dataSource;
    private final Optional<BuildProperties> buildProperties;

    @Value("${app.database.auto-versioning.enabled:true}")
    private boolean autoVersioningEnabled;

    @Value("${app.database.auto-versioning.allow-rollback:false}")
    private boolean allowRollback;

    @Value("${spring.liquibase.change-log:classpath:db/changelog/db-changelog-master.xml}")
    private String changeLogPath;

    private static final String VERSION_TABLE = "app_version";
    private static final String CREATE_VERSION_TABLE = """
        CREATE TABLE IF NOT EXISTS app_version (
            id SERIAL PRIMARY KEY,
            version VARCHAR(50) NOT NULL,
            applied_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
            rollback_from VARCHAR(50),
            notes TEXT
        )
        """;

    /**
     * Sincroniza la base de datos con la versión actual de la aplicación
     */
    public void synchronizeDatabaseVersion() {
        if (!autoVersioningEnabled) {
            log.info("🔒 Versionado automático de BD deshabilitado");
            return;
        }

        try {
            String currentAppVersion = getCurrentApplicationVersion();
            String currentDbVersion = getCurrentDatabaseVersion();

            log.info("📊 Versión de aplicación: {}, Versión de BD: {}",
                    currentAppVersion, currentDbVersion);

            if (currentDbVersion == null) {
                // Primera ejecución - registrar versión actual
                log.info("🚀 Primera ejecución - registrando versión {}", currentAppVersion);
                recordVersionChange(currentAppVersion, null, "Migración inicial");
            } else if (!currentAppVersion.equals(currentDbVersion)) {
                // Versiones diferentes - por ahora solo registramos el cambio
                if (isVersionUpgrade(currentDbVersion, currentAppVersion)) {
                    log.info("⬆️ Upgrade detectado: {} → {}", currentDbVersion, currentAppVersion);
                    recordVersionChange(currentAppVersion, currentDbVersion, "Upgrade detectado");
                } else {
                    log.info("⬇️ Downgrade detectado: {} → {}", currentDbVersion, currentAppVersion);
                    if (allowRollback) {
                        recordVersionChange(currentAppVersion, currentDbVersion, "Rollback detectado");
                    } else {
                        log.warn("⚠️ Rollback automático deshabilitado");
                    }
                }
            } else {
                log.info("✅ Versiones sincronizadas - no se requieren cambios");
            }

        } catch (Exception e) {
            log.error("❌ Error sincronizando versión de base de datos", e);
            // No lanzamos excepción para no impedir el startup
            log.warn("⚠️ Continuando con el startup a pesar del error de versionado");
        }
    }

    /**
     * Obtiene la versión actual de la aplicación
     */
    private String getCurrentApplicationVersion() {
        return buildProperties
                .map(BuildProperties::getVersion)
                .orElse("1.0.0-SNAPSHOT");
    }

    /**
     * Obtiene la versión actual de la base de datos
     */
    private String getCurrentDatabaseVersion() {
        try {
            ensureVersionTableExists();
            
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement stmt = connection.prepareStatement(
                     "SELECT version FROM " + VERSION_TABLE + " ORDER BY applied_at DESC LIMIT 1")) {
                
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return rs.getString("version");
                }
                return null;
            }
        } catch (SQLException e) {
            log.error("Error obteniendo versión de BD", e);
            return null;
        }
    }

    /**
     * Asegura que la tabla de versiones existe
     */
    private void ensureVersionTableExists() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(CREATE_VERSION_TABLE)) {
            stmt.execute();
        }
    }



    /**
     * Registra un cambio de versión en la tabla de control
     */
    private void recordVersionChange(String newVersion, String oldVersion, String notes) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(
                 "INSERT INTO " + VERSION_TABLE + " (version, rollback_from, notes) VALUES (?, ?, ?)")) {
            
            stmt.setString(1, newVersion);
            stmt.setString(2, oldVersion);
            stmt.setString(3, notes);
            stmt.execute();
            
            log.info("📝 Cambio de versión registrado: {} → {}", oldVersion, newVersion);
        } catch (SQLException e) {
            log.error("Error registrando cambio de versión", e);
        }
    }

    /**
     * Determina si una versión es un upgrade respecto a otra
     */
    private boolean isVersionUpgrade(String currentVersion, String targetVersion) {
        // Implementación simple de comparación de versiones
        // Para versiones más complejas, considerar usar una librería como maven-artifact
        try {
            String[] currentParts = currentVersion.replace("-SNAPSHOT", "").split("\\.");
            String[] targetParts = targetVersion.replace("-SNAPSHOT", "").split("\\.");
            
            int maxLength = Math.max(currentParts.length, targetParts.length);
            
            for (int i = 0; i < maxLength; i++) {
                int currentPart = i < currentParts.length ? Integer.parseInt(currentParts[i]) : 0;
                int targetPart = i < targetParts.length ? Integer.parseInt(targetParts[i]) : 0;
                
                if (targetPart > currentPart) {
                    return true;
                } else if (targetPart < currentPart) {
                    return false;
                }
            }
            
            return false; // Versiones iguales
        } catch (NumberFormatException e) {
            log.warn("Error comparando versiones, asumiendo upgrade: {} vs {}", currentVersion, targetVersion);
            return true;
        }
    }

    /**
     * Obtiene información del estado actual de versionado
     */
    public DatabaseVersionInfo getVersionInfo() {
        try {
            String appVersion = getCurrentApplicationVersion();
            String dbVersion = getCurrentDatabaseVersion();
            boolean versionsSynchronized = appVersion.equals(dbVersion);

            return DatabaseVersionInfo.builder()
                    .applicationVersion(appVersion)
                    .databaseVersion(dbVersion)
                    .versionsSynchronized(versionsSynchronized)
                    .autoVersioningEnabled(autoVersioningEnabled)
                    .rollbackAllowed(allowRollback)
                    .build();
        } catch (Exception e) {
            log.error("Error obteniendo información de versión", e);
            return DatabaseVersionInfo.builder()
                    .applicationVersion(getCurrentApplicationVersion())
                    .databaseVersion("ERROR")
                    .versionsSynchronized(false)
                    .autoVersioningEnabled(autoVersioningEnabled)
                    .rollbackAllowed(allowRollback)
                    .build();
        }
    }


}
