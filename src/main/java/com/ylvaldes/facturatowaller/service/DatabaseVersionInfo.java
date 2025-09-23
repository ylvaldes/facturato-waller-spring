package com.ylvaldes.facturatowaller.service;

import lombok.Builder;
import lombok.Data;

/**
 * DTO que contiene información sobre el estado de versionado de la base de datos
 * 
 * @author YasmaniLedesmaValdez
 */
@Data
@Builder
public class DatabaseVersionInfo {
    
    /**
     * Versión actual de la aplicación
     */
    private String applicationVersion;
    
    /**
     * Versión actual de la base de datos
     */
    private String databaseVersion;
    
    /**
     * Indica si las versiones están sincronizadas
     */
    private boolean versionsSynchronized;
    
    /**
     * Indica si el versionado automático está habilitado
     */
    private boolean autoVersioningEnabled;
    
    /**
     * Indica si el rollback automático está permitido
     */
    private boolean rollbackAllowed;
    
    /**
     * Mensaje de estado adicional
     */
    private String statusMessage;
    
    /**
     * Timestamp de la última sincronización
     */
    private String lastSyncTime;
}
