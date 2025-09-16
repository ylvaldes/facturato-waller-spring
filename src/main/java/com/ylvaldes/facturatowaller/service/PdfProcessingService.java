package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.dto.RegistroDto;
import com.ylvaldes.facturatowaller.dto.Status;
import com.ylvaldes.facturatowaller.exception.NotFoundException;
import com.ylvaldes.facturatowaller.factory.MercadoStrategyFactory;
import com.ylvaldes.facturatowaller.strategy.MercadoProcessingStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Servicio principal para el procesamiento de PDFs
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PdfProcessingService {

    private final MercadoStrategyFactory strategyFactory;
    private final UrlService urlService;
    private final MercadoService mercadoService;
    private final RegistroService registroService;
    
    /**
     * Procesa una petición de PDF de forma síncrona
     */
    public ProcessingResultDto processPdf(PdfRequestDto request) {
        log.info("Iniciando procesamiento de PDF - RUT: {}, Serie: {}, Número: {}", 
                request.getRut(), request.getSerie(), request.getNumero());
        
        try {
            // Obtener la estrategia adecuada por RUT
            MercadoProcessingStrategy strategy = strategyFactory.getStrategyByRut(request.getRut());
            
            log.info("Usando estrategia de mercado: {}", strategy.getMercadoName());
            
            // Procesar usando la estrategia
            ProcessingResultDto result = strategy.processComplete(request);
            
            if (result.isSuccess()) {
                log.info("Procesamiento exitoso para {} - PDF: {}, Excel: {}", 
                        strategy.getMercadoName(), result.getPdfFileName(), result.getExcelFileName());
            } else {
                log.error("Error en procesamiento para {}: {}", 
                        strategy.getMercadoName(), result.getErrorMessage());
            }
            
            // Si el procesamiento fue exitoso, guardar registros en la base de datos
            if (result.isSuccess()) {
                try {
                    saveRegistrosToDatabase(request, result, strategy);
                    updateUrlStatus(request, Status.PROCESSED);
                } catch (Exception e) {
                    log.error("Error guardando registros en base de datos: {}", e.getMessage(), e);
                    // No fallar el procesamiento por error en guardado
                }
            }

            return result;

        } catch (IllegalArgumentException e) {
            log.error("RUT no soportado: {}", request.getRut());
            return createErrorResult(request, "RUT no soportado: " + request.getRut());

        } catch (Exception e) {
            log.error("Error inesperado al procesar PDF: {}", e.getMessage(), e);
            return createErrorResult(request, "Error inesperado: " + e.getMessage());
        }
    }
    
    /**
     * Procesa una petición de PDF de forma asíncrona
     */
    @Async
    public CompletableFuture<ProcessingResultDto> processPdfAsync(PdfRequestDto request) {
        log.info("Iniciando procesamiento asíncrono de PDF - RUT: {}", request.getRut());
        
        ProcessingResultDto result = processPdf(request);
        
        return CompletableFuture.completedFuture(result);
    }
    
    /**
     * Procesa múltiples peticiones de forma asíncrona
     */
    @Async
    public CompletableFuture<List<ProcessingResultDto>> processPdfBatch(List<PdfRequestDto> requests) {
        log.info("Iniciando procesamiento en lote de {} PDFs", requests.size());

        List<ProcessingResultDto> results = requests.stream()
            .map(this::processPdf)
            .toList();

        long successCount = results.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
        log.info("Procesamiento en lote completado: {}/{} exitosos", successCount, results.size());

        return CompletableFuture.completedFuture(results);
    }

    /**
     * Procesa múltiples peticiones usando Virtual Threads (Java 21)
     * Preparado para futuras mejoras con Structured Concurrency
     */
    public List<ProcessingResultDto> processPdfBatchStructured(List<PdfRequestDto> requests) {
        log.info("Iniciando procesamiento con virtual threads de {} PDFs", requests.size());

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // Crear futures para cada petición
            var futures = requests.stream()
                .map(request -> CompletableFuture.supplyAsync(() -> {
                    log.debug("Procesando PDF en virtual thread: RUT={}", request.getRut());
                    return processPdf(request);
                }, executor))
                .toList();

            // Esperar a que todas las tareas terminen y recopilar resultados
            List<ProcessingResultDto> results = futures.stream()
                .map(future -> {
                    try {
                        return future.get();
                    } catch (Exception e) {
                        log.error("Error en procesamiento: {}", e.getMessage());
                        return createErrorResult(null, "Error: " + e.getMessage());
                    }
                })
                .toList();

            long successCount = results.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
            log.info("Procesamiento con virtual threads completado: {}/{} exitosos", successCount, results.size());

            return results;

        } catch (Exception e) {
            log.error("Error en procesamiento con virtual threads", e);
            return requests.stream()
                .map(req -> createErrorResult(req, "Error en procesamiento: " + e.getMessage()))
                .toList();
        }
    }
    
    /**
     * Procesa una petición usando un mercado específico
     */
    public ProcessingResultDto processPdfByMercado(String mercadoName, PdfRequestDto request) {
        log.info("Procesando PDF con mercado específico: {}", mercadoName);

        try {
            MercadoProcessingStrategy strategy = strategyFactory.getStrategy(mercadoName);

            // Verificar que la estrategia puede procesar este RUT
            if (!strategy.canProcess(request.getRut())) {
                log.warn("La estrategia {} no puede procesar el RUT {}", mercadoName, request.getRut());
                return createErrorResult(request,
                    String.format("El mercado %s no puede procesar el RUT %s", mercadoName, request.getRut()));
            }

            return strategy.processComplete(request);

        } catch (IllegalArgumentException e) {
            log.error("Mercado no soportado: {}", mercadoName);
            return createErrorResult(request, "Mercado no soportado: " + mercadoName);

        } catch (Exception e) {
            log.error("Error al procesar PDF con mercado {}: {}", mercadoName, e.getMessage(), e);
            return createErrorResult(request, "Error inesperado: " + e.getMessage());
        }
    }

    /**
     * Procesa una petición con preferencia de mercado (útil para RUTs compartidos como Disco/Devoto)
     */
    public ProcessingResultDto processPdfWithPreference(PdfRequestDto request, String preferredMercado) {
        log.info("Procesando PDF con preferencia de mercado: {} - RUT: {}", preferredMercado, request.getRut());

        try {
            MercadoProcessingStrategy strategy = strategyFactory.getStrategyByRutWithPreference(
                request.getRut(), preferredMercado);

            log.info("Usando estrategia de mercado: {}", strategy.getMercadoName());

            ProcessingResultDto result = strategy.processComplete(request);

            if (result.isSuccess()) {
                log.info("Procesamiento exitoso para {} - PDF: {}, Excel: {}",
                        strategy.getMercadoName(), result.getPdfFileName(), result.getExcelFileName());
            } else {
                log.error("Error en procesamiento para {}: {}",
                        strategy.getMercadoName(), result.getErrorMessage());
            }

            return result;

        } catch (IllegalArgumentException e) {
            log.error("RUT no soportado: {}", request.getRut());
            return createErrorResult(request, "RUT no soportado: " + request.getRut());

        } catch (Exception e) {
            log.error("Error inesperado al procesar PDF: {}", e.getMessage(), e);
            return createErrorResult(request, "Error inesperado: " + e.getMessage());
        }
    }
    
    /**
     * Obtiene información sobre los mercados soportados
     */
    public List<String> getSupportedMercados() {
        return strategyFactory.getSupportedMercados();
    }
    
    /**
     * Verifica si un RUT está soportado
     */
    public boolean isRutSupported(String rut) {
        return strategyFactory.isSupportedRut(rut);
    }
    
    /**
     * Verifica si un mercado está soportado
     */
    public boolean isMercadoSupported(String mercadoName) {
        return strategyFactory.isSupported(mercadoName);
    }

    /**
     * Procesa todos los PDFs pendientes de un mercado específico
     */
    @Async
    public CompletableFuture<List<ProcessingResultDto>> processPendingByMercado(String mercadoName) {
        log.info("Iniciando procesamiento de PDFs pendientes para mercado: {}", mercadoName);

        try {
            // Obtener PDFs pendientes del mercado
            List<PdfRequestDto> pendingPdfs = getPendingByMercado(mercadoName);

            if (pendingPdfs.isEmpty()) {
                log.info("No hay PDFs pendientes para el mercado: {}", mercadoName);
                return CompletableFuture.completedFuture(new ArrayList<>());
            }

            log.info("Procesando {} PDFs pendientes para mercado: {}", pendingPdfs.size(), mercadoName);

            // Procesar cada PDF
            List<ProcessingResultDto> results = new ArrayList<>();
            for (PdfRequestDto request : pendingPdfs) {
                try {
                    ProcessingResultDto result = processPdf(request);
                    results.add(result);

                    if (result.isSuccess()) {
                        log.info("PDF procesado exitosamente: {}-{}-{}",
                                request.getRut(), request.getSerie(), request.getNumero());
                    } else {
                        log.error("Error procesando PDF {}-{}-{}: {}",
                                request.getRut(), request.getSerie(), request.getNumero(), result.getErrorMessage());
                    }
                } catch (Exception e) {
                    log.error("Error inesperado procesando PDF {}-{}-{}: {}",
                            request.getRut(), request.getSerie(), request.getNumero(), e.getMessage());

                    ProcessingResultDto errorResult = createErrorResult(request,
                            "Error inesperado: " + e.getMessage());
                    results.add(errorResult);
                }
            }

            long successCount = results.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
            log.info("Procesamiento completado para mercado {}: {} exitosos de {} totales",
                    mercadoName, successCount, results.size());

            return CompletableFuture.completedFuture(results);

        } catch (Exception e) {
            log.error("Error procesando PDFs pendientes para mercado {}: {}", mercadoName, e.getMessage());
            return CompletableFuture.completedFuture(new ArrayList<>());
        }
    }

    /**
     * Procesa todos los PDFs pendientes de todos los mercados
     */
    @Async
    public CompletableFuture<List<ProcessingResultDto>> processAllPending() {
        log.info("Iniciando procesamiento de todos los PDFs pendientes");

        try {
            List<String> mercados = getSupportedMercados();
            List<ProcessingResultDto> allResults = new ArrayList<>();

            for (String mercado : mercados) {
                try {
                    CompletableFuture<List<ProcessingResultDto>> mercadoResults = processPendingByMercado(mercado);
                    List<ProcessingResultDto> results = mercadoResults.get(); // Esperar resultado
                    allResults.addAll(results);
                } catch (Exception e) {
                    log.error("Error procesando PDFs pendientes para mercado {}: {}", mercado, e.getMessage());
                }
            }

            long successCount = allResults.stream().mapToLong(r -> r.isSuccess() ? 1 : 0).sum();
            log.info("Procesamiento global completado: {} exitosos de {} totales",
                    successCount, allResults.size());

            return CompletableFuture.completedFuture(allResults);

        } catch (Exception e) {
            log.error("Error procesando todos los PDFs pendientes: {}", e.getMessage());
            return CompletableFuture.completedFuture(new ArrayList<>());
        }
    }

    /**
     * Obtiene la lista de PDFs pendientes para un mercado específico
     */
    public List<PdfRequestDto> getPendingByMercado(String mercadoIdentifier) {
        log.info("Obteniendo PDFs pendientes para mercado: {}", mercadoIdentifier);

        List<PdfRequestDto> pendingPdfs;

        try {
            // Intentar buscar por nombre primero
            if (mercadoIdentifier.matches("\\d+")) {
                // Si es numérico, buscar por RUT
                Long rut = Long.parseLong(mercadoIdentifier);
                pendingPdfs = urlService.findPendingRequestsByMercadoRut(rut);
            } else {
                // Si no es numérico, buscar por nombre
                pendingPdfs = urlService.findPendingRequestsByMercadoNombre(mercadoIdentifier);
            }
        } catch (NotFoundException e) {
            log.warn("Mercado no encontrado: {}", mercadoIdentifier);
            pendingPdfs = new ArrayList<>();
        } catch (Exception e) {
            log.error("Error obteniendo PDFs pendientes para mercado {}: {}", mercadoIdentifier, e.getMessage());
            pendingPdfs = new ArrayList<>();
        }

        log.info("Encontrados {} PDFs pendientes para mercado: {}", pendingPdfs.size(), mercadoIdentifier);
        return pendingPdfs;
    }

    /**
     * Obtiene la lista de todos los PDFs pendientes
     */
    public List<PdfRequestDto> getAllPending() {
        log.info("Obteniendo todos los PDFs pendientes");

        try {
            List<PdfRequestDto> allPending = urlService.findAllPendingRequests();
            log.info("Total de PDFs pendientes encontrados: {}", allPending.size());
            return allPending;
        } catch (Exception e) {
            log.error("Error obteniendo todos los PDFs pendientes: {}", e.getMessage());
            return new ArrayList<>();
        }
    }



    /**
     * Guarda los registros procesados en la base de datos
     */
    private void saveRegistrosToDatabase(PdfRequestDto request, ProcessingResultDto result,
                                       MercadoProcessingStrategy strategy) {
        try {
            // Obtener los productos procesados de la estrategia
            List<RegistroDto> registros = strategy.getProcessedRegistros();

            if (registros != null && !registros.isEmpty()) {
                // Buscar la URL correspondiente para asociar los registros
                try {
                    // Construir la URL original para buscarla
                    String originalUrl = buildOriginalUrl(request);

                    // Buscar la URL en la base de datos
                    var urlFull = urlService.getByUrl(originalUrl);

                    // Asociar cada registro con la URL y el mercado
                    for (RegistroDto registro : registros) {
                        registro.setIdUrl(urlFull.getId());
                        registro.setIdMercado(urlFull.getMercado().getId());
                    }

                    // Guardar todos los registros en lote
                    List<Long> savedIds = registroService.createBatch(registros);
                    log.info("Guardados {} registros en base de datos para URL {}: {}",
                            savedIds.size(), urlFull.getId(), savedIds);

                } catch (NotFoundException e) {
                    log.warn("URL no encontrada en base de datos para request: {}-{}-{}",
                            request.getRut(), request.getSerie(), request.getNumero());
                }
            } else {
                log.warn("No hay registros para guardar en base de datos");
            }
        } catch (Exception e) {
            log.error("Error guardando registros en base de datos: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Actualiza el status de una URL en la base de datos
     */
    private void updateUrlStatus(PdfRequestDto request, Status newStatus) {
        try {
            String originalUrl = buildOriginalUrl(request);
            var urlFull = urlService.getByUrl(originalUrl);
            urlService.changeStatus(urlFull.getId(), newStatus);
            log.info("Status de URL {} actualizado a: {}", urlFull.getId(), newStatus);
        } catch (NotFoundException e) {
            log.warn("URL no encontrada para actualizar status: {}-{}-{}",
                    request.getRut(), request.getSerie(), request.getNumero());
        } catch (Exception e) {
            log.error("Error actualizando status de URL: {}", e.getMessage(), e);
        }
    }

    /**
     * Construye la URL original a partir de los datos del request
     */
    private String buildOriginalUrl(PdfRequestDto request) {
        // Formato típico: https://cfe.rondanet.com/cgi-bin/Publicacion.cgi?rut,tipoCFE,serie,numero,total,fecha,hash
        return String.format("https://cfe.rondanet.com/cgi-bin/Publicacion.cgi?%s,%s,%s,%s,%s,%s,%s",
                request.getRut(),
                request.getTipoCFE() != null ? request.getTipoCFE() : "101",
                request.getSerie(),
                request.getNumero(),
                request.getTotal(),
                request.getFecha(),
                request.getCodigoSeguridad());
    }

    /**
     * Crea un resultado de error
     */
    private ProcessingResultDto createErrorResult(PdfRequestDto request, String errorMessage) {
        return ProcessingResultDto.builder()
            .rut(request.getRut())
            .serie(request.getSerie())
            .numero(request.getNumero())
            .total(request.getTotal())
            .success(false)
            .errorMessage(errorMessage)
            .processedAt(LocalDateTime.now())
            .build();
    }
}
