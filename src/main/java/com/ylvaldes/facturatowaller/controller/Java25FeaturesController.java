package com.ylvaldes.facturatowaller.controller;

import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.service.Java25EnhancedProcessingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controlador que demuestra las nuevas características de Java 25
 * 
 * @author YasmaniLedesmaValdez
 */
@Slf4j
@RestController
@RequestMapping("/java25")
@RequiredArgsConstructor
@Tag(name = "Java 25 Features", description = "APIs que demuestran las nuevas características de Java 25")
public class Java25FeaturesController {
    
    private final Java25EnhancedProcessingService enhancedService;
    
    /**
     * Demuestra pattern matching mejorado con diferentes tipos de entrada
     */
    @PostMapping("/pattern-matching")
    @Operation(summary = "Pattern Matching Mejorado", 
               description = "Demuestra el pattern matching mejorado de Java 25 con diferentes tipos de entrada")
    public ResponseEntity<ProcessingResultDto> demonstratePatternMatching(
            @RequestBody @Parameter(description = "Puede ser PdfRequestDto, String (RUT), Integer o Long") 
            Object request) {
        
        log.info("Demostrando pattern matching con tipo: {}", 
                request != null ? request.getClass().getSimpleName() : "null");
        
        ProcessingResultDto result = enhancedService.processWithEnhancedPatternMatching(request);
        return ResponseEntity.ok(result);
    }
    
    /**
     * Demuestra validación usando pattern matching con primitivos
     */
    @PostMapping("/validate")
    @Operation(summary = "Validación con Primitivos", 
               description = "Demuestra pattern matching con tipos primitivos (JEP 488)")
    public ResponseEntity<Map<String, Object>> validateWithPrimitives(
            @RequestBody @Parameter(description = "Valor a validar (puede ser cualquier tipo)") 
            Object value) {
        
        log.info("Validando valor de tipo: {}", 
                value != null ? value.getClass().getSimpleName() : "null");
        
        boolean isValid = enhancedService.validateRequest(value);
        
        return ResponseEntity.ok(Map.of(
            "value", value != null ? value : "null",
            "type", value != null ? value.getClass().getSimpleName() : "null",
            "isValid", isValid,
            "javaFeature", "JEP 488: Primitive Types in Patterns"
        ));
    }
    
    /**
     * Demuestra Structured Concurrency para procesamiento paralelo
     */
    @PostMapping("/structured-concurrency")
    @Operation(summary = "Structured Concurrency", 
               description = "Demuestra Structured Concurrency de Java 25 (JEP 499)")
    public ResponseEntity<Map<String, Object>> demonstrateStructuredConcurrency(
            @Valid @RequestBody List<PdfRequestDto> requests) {
        
        log.info("Demostrando structured concurrency con {} peticiones", requests.size());
        
        long startTime = System.currentTimeMillis();
        List<ProcessingResultDto> results = enhancedService.processMultipleWithStructuredConcurrency(requests);
        long endTime = System.currentTimeMillis();
        
        long successCount = results.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
        
        return ResponseEntity.ok(Map.of(
            "totalRequests", requests.size(),
            "successfulResults", successCount,
            "failedResults", requests.size() - successCount,
            "processingTimeMs", endTime - startTime,
            "results", results,
            "javaFeature", "JEP 499: Structured Concurrency (Fourth Preview)",
            "benefits", List.of(
                "Mejor manejo de errores",
                "Cancelación automática de tareas relacionadas",
                "Código más legible y mantenible"
            )
        ));
    }
    
    /**
     * Demuestra Stream Gatherers para operaciones de stream avanzadas
     */
    @PostMapping("/stream-gatherers")
    @Operation(summary = "Stream Gatherers", 
               description = "Demuestra Stream Gatherers de Java 25 (JEP 485)")
    public ResponseEntity<Map<String, Object>> demonstrateStreamGatherers(
            @Valid @RequestBody List<PdfRequestDto> requests) {
        
        log.info("Demostrando stream gatherers con {} peticiones", requests.size());
        
        long startTime = System.currentTimeMillis();
        List<ProcessingResultDto> results = enhancedService.processWithStreamGatherers(requests);
        long endTime = System.currentTimeMillis();
        
        long successCount = results.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
        
        return ResponseEntity.ok(Map.of(
            "totalRequests", requests.size(),
            "successfulResults", successCount,
            "failedResults", requests.size() - successCount,
            "processingTimeMs", endTime - startTime,
            "results", results,
            "javaFeature", "JEP 485: Stream Gatherers",
            "description", "Nueva API para operaciones de stream más complejas y eficientes",
            "batchSize", 5
        ));
    }
    
    /**
     * Endpoint informativo sobre las características de Java 25 implementadas
     */
    @GetMapping("/features")
    @Operation(summary = "Características Java 25", 
               description = "Lista las características de Java 25 implementadas en este proyecto")
    public ResponseEntity<Map<String, Object>> getJava25Features() {
        
        return ResponseEntity.ok(Map.of(
            "javaVersion", "25",
            "implementedFeatures", List.of(
                Map.of(
                    "jep", "JEP 488",
                    "name", "Primitive Types in Patterns, instanceof, and switch (Second Preview)",
                    "description", "Permite usar tipos primitivos en pattern matching",
                    "endpoint", "/java25/pattern-matching"
                ),
                Map.of(
                    "jep", "JEP 499", 
                    "name", "Structured Concurrency (Fourth Preview)",
                    "description", "Trata grupos de tareas relacionadas como una unidad de trabajo",
                    "endpoint", "/java25/structured-concurrency"
                ),
                Map.of(
                    "jep", "JEP 485",
                    "name", "Stream Gatherers",
                    "description", "Nueva API para operaciones de stream más complejas",
                    "endpoint", "/java25/stream-gatherers"
                )
            ),
            "permanentFeatures", List.of(
                "JEP 484: Class-File API",
                "JEP 486: Permanently Disable the Security Manager",
                "JEP 491: Synchronize Virtual Threads Without Pinning"
            ),
            "benefits", List.of(
                "Mejor rendimiento en aplicaciones nativas",
                "Código más expresivo y legible",
                "Mejor manejo de concurrencia",
                "APIs más modernas y eficientes"
            )
        ));
    }
}

