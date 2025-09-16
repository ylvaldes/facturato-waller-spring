package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Servicio que demuestra características avanzadas de Java 21
 * preparado para futuras características de Java 24
 * incluyendo pattern matching mejorado y concurrencia estructurada
 *
 * @author YasmaniLedesmaValdez
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Java24EnhancedProcessingService {
    
    private final PdfProcessingService pdfProcessingService;
    
    /**
     * Procesa peticiones usando pattern matching mejorado de Java 21
     * Preparado para futuras características de Java 24
     */
    public ProcessingResultDto processWithEnhancedPatternMatching(Object request) {
        if (request instanceof PdfRequestDto pdfReq) {
            if (pdfReq.getRut() != null && !pdfReq.getRut().isEmpty()) {
                log.info("Procesando petición PDF válida: RUT={}", pdfReq.getRut());
                return pdfProcessingService.processPdf(pdfReq);
            } else {
                log.warn("Petición PDF con RUT inválido");
                return createErrorResult("RUT requerido");
            }
        } else if (request instanceof String rutString) {
            if (rutString.matches("\\d{12}")) {
                log.info("Creando petición desde RUT string: {}", rutString);
                var newRequest = new PdfRequestDto();
                newRequest.setRut(rutString);
                newRequest.setSerie("A");
                newRequest.setNumero("1");
                return pdfProcessingService.processPdf(newRequest);
            } else {
                return createErrorResult("Formato de RUT inválido");
            }
        } else if (request instanceof Integer rutInt && rutInt > 0) {
            log.info("Creando petición desde RUT integer: {}", rutInt);
            var newRequest = new PdfRequestDto();
            newRequest.setRut(String.valueOf(rutInt));
            newRequest.setSerie("A");
            newRequest.setNumero("1");
            return pdfProcessingService.processPdf(newRequest);
        } else if (request instanceof Long rutLong && rutLong > 0L) {
            log.info("Creando petición desde RUT long: {}", rutLong);
            var newRequest = new PdfRequestDto();
            newRequest.setRut(String.valueOf(rutLong));
            newRequest.setSerie("A");
            newRequest.setNumero("1");
            return pdfProcessingService.processPdf(newRequest);
        } else if (request == null) {
            log.error("Petición nula recibida");
            return createErrorResult("Petición no puede ser nula");
        } else {
            log.error("Tipo de petición no soportado: {}", request.getClass().getSimpleName());
            return createErrorResult("Tipo de petición no soportado: " + request.getClass().getSimpleName());
        }
    }
    
    /**
     * Valida peticiones usando pattern matching de Java 21
     * Preparado para futuras mejoras con primitivos en Java 24
     */
    public boolean validateRequest(Object value) {
        if (value instanceof Integer i && i > 0 && i < Integer.MAX_VALUE) {
            log.debug("Validando entero: {}", i);
            return true;
        } else if (value instanceof Long l && l > 0L && l < Long.MAX_VALUE) {
            log.debug("Validando long: {}", l);
            return true;
        } else if (value instanceof Double d && d > 0.0 && Double.isFinite(d)) {
            log.debug("Validando double: {}", d);
            return true;
        } else if (value instanceof String s && s != null && !s.trim().isEmpty()) {
            log.debug("Validando string: {}", s);
            return true;
        } else if (value instanceof PdfRequestDto req && req.getRut() != null && req.getSerie() != null) {
            log.debug("Validando PdfRequestDto: RUT={}, Serie={}", req.getRut(), req.getSerie());
            return true;
        } else if (value == null) {
            log.warn("Valor nulo no es válido");
            return false;
        } else {
            log.warn("Tipo no soportado para validación: {}", value.getClass().getSimpleName());
            return false;
        }
    }
    
    /**
     * Procesa múltiples peticiones usando concurrencia avanzada
     * Simula structured concurrency usando CompletableFuture y Virtual Threads
     */
    public List<ProcessingResultDto> processMultipleWithStructuredConcurrency(List<PdfRequestDto> requests) {
        log.info("Iniciando procesamiento con concurrencia estructurada para {} peticiones", requests.size());

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // Crear futures para cada petición
            var futures = requests.stream()
                .map(request -> CompletableFuture.supplyAsync(() -> {
                    log.debug("Procesando en virtual thread: RUT={}", request.getRut());
                    return pdfProcessingService.processPdf(request);
                }, executor))
                .toList();

            // Esperar a que todas las tareas terminen
            var results = futures.stream()
                .map(future -> {
                    try {
                        return future.get();
                    } catch (Exception e) {
                        log.error("Error en procesamiento: {}", e.getMessage());
                        return createErrorResult("Error: " + e.getMessage());
                    }
                })
                .toList();

            long successCount = results.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
            log.info("Procesamiento concurrente completado: {}/{} exitosos", successCount, results.size());

            return results;

        } catch (Exception e) {
            log.error("Error en procesamiento concurrente", e);
            return requests.stream()
                .map(req -> createErrorResult("Error: " + e.getMessage()))
                .toList();
        }
    }
    
    /**
     * Demuestra procesamiento en lotes usando streams de Java 21
     * Preparado para futuras mejoras con Stream Gatherers de Java 24
     */
    public List<ProcessingResultDto> processWithStreamGatherers(List<PdfRequestDto> requests) {
        log.info("Procesando en lotes para {} peticiones", requests.size());

        // Simular gatherers procesando en lotes de 5
        int batchSize = 5;
        List<ProcessingResultDto> results = new java.util.ArrayList<>();

        for (int i = 0; i < requests.size(); i += batchSize) {
            int endIndex = Math.min(i + batchSize, requests.size());
            List<PdfRequestDto> batch = requests.subList(i, endIndex);

            log.debug("Procesando lote de {} elementos", batch.size());
            List<ProcessingResultDto> batchResults = batch.stream()
                .map(pdfProcessingService::processPdf)
                .toList();

            results.addAll(batchResults);
        }

        return results;
    }
    
    /**
     * Método auxiliar para crear resultados de error
     */
    private ProcessingResultDto createErrorResult(String errorMessage) {
        var result = new ProcessingResultDto();
        result.setSuccess(false);
        result.setErrorMessage(errorMessage);
        result.setProcessedAt(LocalDateTime.now());
        return result;
    }
}
