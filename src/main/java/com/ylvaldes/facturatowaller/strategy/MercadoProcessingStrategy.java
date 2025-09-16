package com.ylvaldes.facturatowaller.strategy;


import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.dto.RegistroDto;

import java.util.List;

/**
 * Interfaz Strategy para el procesamiento de PDFs por mercado
 */
public interface MercadoProcessingStrategy {
    
    /**
     * Obtiene el nombre del mercado que maneja esta estrategia
     */
    String getMercadoName();
    
    /**
     * Verifica si esta estrategia puede procesar el RUT dado
     */
    boolean canProcess(String rut);
    
    /**
     * Descarga el PDF desde la API del mercado
     */
    String downloadPdf(PdfRequestDto request);
    
    /**
     * Procesa el PDF descargado y extrae los datos
     */
    ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request);

    /**
     * Obtiene los registros procesados para guardar en base de datos
     */
    List<RegistroDto> getProcessedRegistros();

    /**
     * Procesa completamente una petición (descarga + procesamiento)
     */
    default ProcessingResultDto processComplete(PdfRequestDto request) {
        long startTime = System.currentTimeMillis();
        
        try {
            // Descargar PDF
            String pdfFilePath = downloadPdf(request);
            if (pdfFilePath == null) {
                return ProcessingResultDto.builder()
                    .mercado(getMercadoName())
                    .rut(request.getRut())
                    .serie(request.getSerie())
                    .numero(request.getNumero())
                    .success(false)
                    .errorMessage("Error al descargar PDF")
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .build();
            }
            
            // Procesar PDF
            ProcessingResultDto result = processPdf(pdfFilePath, request);
            result.setProcessingTimeMs(System.currentTimeMillis() - startTime);
            
            return result;
            
        } catch (Exception e) {
            return ProcessingResultDto.builder()
                .mercado(getMercadoName())
                .rut(request.getRut())
                .serie(request.getSerie())
                .numero(request.getNumero())
                .success(false)
                .errorMessage("Error inesperado: " + e.getMessage())
                .processingTimeMs(System.currentTimeMillis() - startTime)
                .build();
        }
    }
}
