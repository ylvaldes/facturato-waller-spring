package com.ylvaldes.facturatowaller.service;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * DTO que representa una entrada en el historial de versiones
 * 
 * @author YasmaniLedesmaValdez
 */
@Data
@Builder
public class VersionHistoryEntry {
    
    /**
     * Versión aplicada
     */
    private String version;
    
    /**
     * Fecha y hora de aplicación
     */
    private LocalDateTime appliedAt;
    
    /**
     * Versión desde la cual se hizo rollback (si aplica)
     */
    private String rollbackFrom;
    
    /**
     * Notas adicionales sobre el cambio
     */
    private String notes;
}
