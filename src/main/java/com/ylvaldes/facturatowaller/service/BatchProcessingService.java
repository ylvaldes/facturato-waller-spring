package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.dto.BatchProcessingResultDto;
import com.ylvaldes.facturatowaller.dto.PendingDataDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.dto.Status;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Servicio para procesamiento en lote de datos pendientes
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BatchProcessingService {

    private final UrlService urlService;
    private final PdfProcessingService pdfProcessingService;
    
    /**
     * Procesa todos los datos pendientes de la API externa
     * Replica la funcionalidad de LeerPDF.main()
     */
    public BatchProcessingResultDto processPendingData() {
        log.info("=== INICIANDO PROCESAMIENTO EN LOTE ===");
        
        LocalDateTime startTime = LocalDateTime.now();
        List<String> errors = new ArrayList<>();
        List<ProcessingResultDto> results = new ArrayList<>();
        int statusUpdated = 0;
        
        try {
            // 1. Obtener datos pendientes desde la API externa
            List<PendingDataDto> pendingData = urlService.findPendingData();
            
            if (pendingData.isEmpty()) {
                log.info("No hay datos pendientes para procesar");
                return createEmptyResult(startTime);
            }
            
            log.info("Procesando {} registros pendientes", pendingData.size());
            
            // 2. Procesar cada registro
            for (PendingDataDto pendingItem : pendingData) {
                try {
                    log.info("Procesando registro ID: {} Nombre Mercado: {} - RUT: {}, Serie: {}, Número: {}",
                            pendingItem.getNombre(),
                            pendingItem.getIdUrl(), pendingItem.getRut(), 
                            pendingItem.getSerie(), pendingItem.getNumero());
                    
                    // Convertir a PdfRequestDto y procesar
                    ProcessingResultDto result = pdfProcessingService.processPdf(pendingItem.toPdfRequestDto());
                    results.add(result);
                    
                    // Si el procesamiento fue exitoso, actualizar estado en la API externa
                    if (result.isSuccess()) {
                        boolean statusUpdateSuccess = urlService.changeStatus(pendingItem.getIdUrl(), Status.PROCESSED);
                        if (statusUpdateSuccess) {
                            statusUpdated++;
                            log.info("Estado actualizado exitosamente para ID: {}", pendingItem.getIdUrl());
                        } else {
                            log.warn("No se pudo actualizar el estado para ID: {}", pendingItem.getIdUrl());
                            errors.add("Error al actualizar estado para ID: " + pendingItem.getIdUrl());
                        }
                    } else {
                        log.warn("Procesamiento falló para ID: {} - {}", pendingItem.getIdUrl(), result.getErrorMessage());
                        errors.add("Procesamiento falló para ID " + pendingItem.getIdUrl() + ": " + result.getErrorMessage());
                    }
                    
                } catch (Exception e) {
                    log.error("Error al procesar registro ID {}: {}", pendingItem.getIdUrl(), e.getMessage(), e);
                    errors.add("Error inesperado para ID " + pendingItem.getIdUrl() + ": " + e.getMessage());
                    
                    // Crear resultado de error
                    ProcessingResultDto errorResult = ProcessingResultDto.builder()
                        .rut(String.valueOf(pendingItem.getRut()))
                        .serie(pendingItem.getSerie())
                        .numero(pendingItem.getNumero())
                        .success(false)
                        .errorMessage(e.getMessage())
                        .processedAt(LocalDateTime.now())
                        .build();
                    results.add(errorResult);
                }
            }
            
            LocalDateTime endTime = LocalDateTime.now();
            
            // 3. Crear resultado del lote
            BatchProcessingResultDto batchResult = BatchProcessingResultDto.builder()
                .totalRecords(pendingData.size())
                .statusUpdated(statusUpdated)
                .startTime(startTime)
                .endTime(endTime)
                .results(results)
                .errors(errors)
                .build();
            
            batchResult.calculateStats();
            
            log.info("=== PROCESAMIENTO EN LOTE COMPLETADO ===");
            log.info("Total: {}, Exitosos: {}, Fallidos: {}, Estados actualizados: {}, Tiempo: {}ms", 
                    batchResult.getTotalRecords(), 
                    batchResult.getSuccessfulProcessed(),
                    batchResult.getFailedProcessed(),
                    batchResult.getStatusUpdated(),
                    batchResult.getProcessingTimeMs());
            
            return batchResult;
            
        } catch (Exception e) {
            log.error("Error crítico en procesamiento en lote: {}", e.getMessage(), e);
            
            LocalDateTime endTime = LocalDateTime.now();
            errors.add("Error crítico: " + e.getMessage());
            
            BatchProcessingResultDto errorResult = BatchProcessingResultDto.builder()
                .totalRecords(0)
                .successfulProcessed(0)
                .failedProcessed(0)
                .statusUpdated(statusUpdated)
                .startTime(startTime)
                .endTime(endTime)
                .results(results)
                .errors(errors)
                .build();
            
            errorResult.calculateStats();
            return errorResult;
        }
    }
    
    /**
     * Procesa datos pendientes de forma asíncrona
     */
    @Async
    public CompletableFuture<BatchProcessingResultDto> processPendingDataAsync() {
        log.info("Iniciando procesamiento asíncrono de datos pendientes");
        
        BatchProcessingResultDto result = processPendingData();
        
        return CompletableFuture.completedFuture(result);
    }
    
    /**
     * Crea un resultado vacío cuando no hay datos pendientes
     */
    private BatchProcessingResultDto createEmptyResult(LocalDateTime startTime) {
        LocalDateTime endTime = LocalDateTime.now();
        
        BatchProcessingResultDto result = BatchProcessingResultDto.builder()
            .totalRecords(0)
            .successfulProcessed(0)
            .failedProcessed(0)
            .statusUpdated(0)
            .startTime(startTime)
            .endTime(endTime)
            .results(new ArrayList<>())
            .errors(new ArrayList<>())
            .build();
        
        result.calculateStats();
        return result;
    }
}
