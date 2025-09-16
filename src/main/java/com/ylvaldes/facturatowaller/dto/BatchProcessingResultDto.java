package com.ylvaldes.facturatowaller.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO para el resultado del procesamiento en lote de datos pendientes
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchProcessingResultDto {
    
    private int totalRecords;
    private int successfulProcessed;
    private int failedProcessed;
    private int statusUpdated;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long processingTimeMs;
    private List<ProcessingResultDto> results;
    private List<String> errors;
    
    /**
     * Calcula estadísticas del procesamiento
     */
    public void calculateStats() {
        if (results != null) {
            successfulProcessed = (int) results.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
            failedProcessed = totalRecords - successfulProcessed;
        }
        
        if (startTime != null && endTime != null) {
            processingTimeMs = java.time.Duration.between(startTime, endTime).toMillis();
        }
    }
    
    /**
     * Obtiene el porcentaje de éxito
     */
    public double getSuccessPercentage() {
        if (totalRecords == 0) return 0.0;
        return (double) successfulProcessed / totalRecords * 100.0;
    }
    
    /**
     * Verifica si el procesamiento fue completamente exitoso
     */
    public boolean isCompletelySuccessful() {
        return failedProcessed == 0 && totalRecords > 0;
    }
}
