package com.ylvaldes.facturatowaller.controller;

import com.ylvaldes.facturatowaller.dto.BatchProcessingResultDto;
import com.ylvaldes.facturatowaller.dto.PendingDataDto;
import com.ylvaldes.facturatowaller.dto.Status;
import com.ylvaldes.facturatowaller.service.BatchProcessingService;
import com.ylvaldes.facturatowaller.service.UrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Controlador para procesamiento en lote de datos pendientes
 * Replica la funcionalidad de LeerPDF.main()
 */
@Slf4j
@RestController
@RequestMapping("/batch")
@RequiredArgsConstructor
@Tag(name = "Batch Processing", description = "APIs para procesamiento en lote de datos pendientes")
public class BatchProcessingController {

    private final BatchProcessingService batchProcessingService;
    private final UrlService urlService;

    /**
     * Procesa todos los datos pendientes de forma síncrona
     * Replica exactamente la funcionalidad de LeerPDF.main()
     */
    @PostMapping("/process-pending")
    @Operation(summary = "Procesar datos pendientes",
               description = "Obtiene datos pendientes de la API externa y los procesa")
    public ResponseEntity<BatchProcessingResultDto> processPendingData() {

        // Procesar datos pendientes
        BatchProcessingResultDto result = batchProcessingService.processPendingData();

        // Determinar código de respuesta HTTP
        if (result.isCompletelySuccessful()) {
            return ResponseEntity.ok(result);
        } else if (result.getSuccessfulProcessed() > 0) {
            return ResponseEntity.status(207).body(result); // 207 Multi-Status
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * Procesa todos los datos pendientes de forma asíncrona
     */
    @PostMapping("/process-pending/async")
    @Operation(summary = "Procesar datos pendientes asíncrono",
               description = "Procesa datos pendientes de forma asíncrona")
    public ResponseEntity<CompletableFuture<BatchProcessingResultDto>> processPendingDataAsync() {
        log.info("Iniciando procesamiento asíncrono de datos pendientes");
        CompletableFuture<BatchProcessingResultDto> future = batchProcessingService.processPendingDataAsync();
        return ResponseEntity.accepted().body(future);
    }
}
