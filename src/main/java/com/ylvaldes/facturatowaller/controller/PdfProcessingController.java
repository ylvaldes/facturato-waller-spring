package com.ylvaldes.facturatowaller.controller;


import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.service.PdfProcessingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Controlador REST para el procesamiento de PDFs
 */
@Slf4j
@RestController
@RequestMapping("/pdf")
@RequiredArgsConstructor
@Tag(name = "PDF Processing", description = "APIs para procesamiento de PDFs de mercados")
public class PdfProcessingController {
    
    private final PdfProcessingService pdfProcessingService;
    
    /**
     * Procesa un PDF de forma síncrona
     */
    @PostMapping("/process")
    @Operation(summary = "Procesar PDF", description = "Procesa un PDF de mercado de forma síncrona")
    public ResponseEntity<ProcessingResultDto> processPdf(
            @Valid @RequestBody PdfRequestDto request) {
        
        log.info("Recibida petición de procesamiento: RUT={}, Serie={}, Número={}", 
                request.getRut(), request.getSerie(), request.getNumero());
        
        ProcessingResultDto result = pdfProcessingService.processPdf(request);
        
        HttpStatus status = result.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(result);
    }
    
    /**
     * Procesa un PDF de forma asíncrona
     */
    @PostMapping("/process/async")
    @Operation(summary = "Procesar PDF asíncrono", description = "Procesa un PDF de mercado de forma asíncrona")
    public ResponseEntity<CompletableFuture<ProcessingResultDto>> processPdfAsync(
            @Valid @RequestBody PdfRequestDto request) {
        
        log.info("Recibida petición de procesamiento asíncrono: RUT={}", request.getRut());
        
        CompletableFuture<ProcessingResultDto> future = pdfProcessingService.processPdfAsync(request);
        
        return ResponseEntity.accepted().body(future);
    }
    
    /**
     * Procesa múltiples PDFs en lote
     */
    @PostMapping("/process/batch")
    @Operation(summary = "Procesar PDFs en lote", description = "Procesa múltiples PDFs de forma asíncrona")
    public ResponseEntity<CompletableFuture<List<ProcessingResultDto>>> processPdfBatch(
            @Valid @RequestBody List<PdfRequestDto> requests) {
        
        log.info("Recibida petición de procesamiento en lote: {} PDFs", requests.size());
        
        if (requests.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        CompletableFuture<List<ProcessingResultDto>> future = pdfProcessingService.processPdfBatch(requests);
        
        return ResponseEntity.accepted().body(future);
    }
    
    /**
     * Procesa un PDF usando un mercado específico
     */
    @PostMapping("/process/{mercado}")
    @Operation(summary = "Procesar PDF por mercado", description = "Procesa un PDF usando un mercado específico")
    public ResponseEntity<ProcessingResultDto> processPdfByMercado(
            @Parameter(description = "Nombre del mercado") @PathVariable String mercado,
            @Valid @RequestBody PdfRequestDto request) {

        log.info("Recibida petición para mercado específico: {}", mercado);

        ProcessingResultDto result = pdfProcessingService.processPdfByMercado(mercado, request);

        HttpStatus status = result.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(result);
    }

    /**
     * Procesa un PDF con preferencia de mercado (útil para RUTs compartidos)
     */
    @PostMapping("/process/preference/{mercado}")
    @Operation(summary = "Procesar PDF con preferencia",
               description = "Procesa un PDF con preferencia de mercado para RUTs compartidos (ej: Disco/Devoto)")
    public ResponseEntity<ProcessingResultDto> processPdfWithPreference(
            @Parameter(description = "Mercado preferido") @PathVariable String mercado,
            @Valid @RequestBody PdfRequestDto request) {

        log.info("Recibida petición con preferencia de mercado: {}", mercado);

        ProcessingResultDto result = pdfProcessingService.processPdfWithPreference(request, mercado);

        HttpStatus status = result.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(result);
    }
    
    /**
     * Obtiene los mercados soportados
     */
    @GetMapping("/mercados")
    @Operation(summary = "Obtener mercados soportados", description = "Lista todos los mercados soportados")
    public ResponseEntity<List<String>> getSupportedMercados() {
        List<String> mercados = pdfProcessingService.getSupportedMercados();
        return ResponseEntity.ok(mercados);
    }
    
    /**
     * Verifica si un RUT está soportado
     */
    @GetMapping("/rut/{rut}/supported")
    @Operation(summary = "Verificar RUT soportado", description = "Verifica si un RUT está soportado")
    public ResponseEntity<Boolean> isRutSupported(
            @Parameter(description = "RUT a verificar") @PathVariable String rut) {
        
        boolean supported = pdfProcessingService.isRutSupported(rut);
        return ResponseEntity.ok(supported);
    }
    
    /**
     * Verifica si un mercado está soportado
     */
    @GetMapping("/mercado/{mercado}/supported")
    @Operation(summary = "Verificar mercado soportado", description = "Verifica si un mercado está soportado")
    public ResponseEntity<Boolean> isMercadoSupported(
            @Parameter(description = "Nombre del mercado") @PathVariable String mercado) {
        
        boolean supported = pdfProcessingService.isMercadoSupported(mercado);
        return ResponseEntity.ok(supported);
    }
    
    /**
     * Procesa todos los PDFs pendientes por mercado
     */
    @PostMapping("/process/pending/{mercado}")
    @Operation(summary = "Procesar PDFs pendientes por mercado",
               description = "Procesa todos los PDFs pendientes de un mercado específico (por nombre o RUT)")
    public ResponseEntity<CompletableFuture<List<ProcessingResultDto>>> processPendingByMercado(
            @Parameter(description = "Nombre o RUT del mercado") @PathVariable String mercado) {

        log.info("Recibida petición para procesar PDFs pendientes del mercado: {}", mercado);

        CompletableFuture<List<ProcessingResultDto>> future = pdfProcessingService.processPendingByMercado(mercado);

        return ResponseEntity.accepted().body(future);
    }

    /**
     * Procesa todos los PDFs pendientes de todos los mercados
     */
    @PostMapping("/process/pending/all")
    @Operation(summary = "Procesar todos los PDFs pendientes",
               description = "Procesa todos los PDFs pendientes de todos los mercados")
    public ResponseEntity<CompletableFuture<List<ProcessingResultDto>>> processAllPending() {

        log.info("Recibida petición para procesar todos los PDFs pendientes");

        CompletableFuture<List<ProcessingResultDto>> future = pdfProcessingService.processAllPending();

        return ResponseEntity.accepted().body(future);
    }

    /**
     * Obtiene la lista de PDFs pendientes por mercado
     */
    @GetMapping("/pending/{mercado}")
    @Operation(summary = "Obtener PDFs pendientes por mercado",
               description = "Lista todos los PDFs pendientes de un mercado específico (por nombre o RUT)")
    public ResponseEntity<List<PdfRequestDto>> getPendingByMercado(
            @Parameter(description = "Nombre o RUT del mercado") @PathVariable String mercado) {

        log.info("Consultando PDFs pendientes del mercado: {}", mercado);

        List<PdfRequestDto> pending = pdfProcessingService.getPendingByMercado(mercado);

        return ResponseEntity.ok(pending);
    }

    /**
     * Obtiene la lista de todos los PDFs pendientes
     */
    @GetMapping("/pending/all")
    @Operation(summary = "Obtener todos los PDFs pendientes",
               description = "Lista todos los PDFs pendientes de todos los mercados")
    public ResponseEntity<List<PdfRequestDto>> getAllPending() {

        log.info("Consultando todos los PDFs pendientes");

        List<PdfRequestDto> pending = pdfProcessingService.getAllPending();

        return ResponseEntity.ok(pending);
    }
}
