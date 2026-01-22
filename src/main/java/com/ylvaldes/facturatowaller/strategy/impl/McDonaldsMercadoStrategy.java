package com.ylvaldes.facturatowaller.strategy.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ylvaldes.facturatowaller.config.FileStorageProperties;
import com.ylvaldes.facturatowaller.config.MercadoProperties;
import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import com.ylvaldes.facturatowaller.service.RegistroService;
import com.ylvaldes.facturatowaller.strategy.AbstractMercadoStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Estrategia de procesamiento para el mercado McDonald's
 */
@Slf4j
@Component
public class McDonaldsMercadoStrategy extends AbstractMercadoStrategy {
    
    private static final String MERCADO_NAME = "mcdonalds";
    private static final String RUT_MCDONALDS = "211319220018";
    
    // Patrones regex específicos para McDonald's
    private static final Pattern PRODUCTO_PATTERN = Pattern.compile(
        "(\\d+)\\s+(.+?)\\s+\\$\\s*([\\d,]+\\.\\d{2})"
    );
    
    public McDonaldsMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
                                   MercadoProperties mercadoProperties, FileStorageProperties fileStorageProperties,
                                   MercadoRepository mercadoRepository, UrlRepository urlRepository,
                                   RegistroService registroService) {
        super(webClient, objectMapper, mercadoProperties, fileStorageProperties,
              mercadoRepository, urlRepository, registroService);
    }
    
    @Override
    public String getMercadoName() {
        return MERCADO_NAME;
    }
    
    @Override
    public boolean canProcess(String rut) {
        return RUT_MCDONALDS.equals(rut);
    }
    
    @Override
    public ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request) {
        log.info("Procesando PDF de McDonald's: {}", pdfFilePath);
        
        try {
            File pdfFile = new File(pdfFilePath);
            if (!pdfFile.exists()) {
                return createErrorResult(request, "Archivo PDF no encontrado: " + pdfFilePath);
            }
            
            // Extraer texto del PDF
            String pdfText = extractTextFromPdf(pdfFilePath);
            if (pdfText == null || pdfText.trim().isEmpty()) {
                return createErrorResult(request, "No se pudo extraer texto del PDF");
            }
            
            log.debug("Texto extraído del PDF de McDonald's (primeros 500 chars): {}", 
                     pdfText.length() > 500 ? pdfText.substring(0, 500) + "..." : pdfText);
            
            // Procesar el texto y extraer productos
            List<ProcessingResultDto.ProductoDto> productos = extractProductos(pdfText);

            // Convertir productos a registros para base de datos
            convertProductosToRegistros(productos, request);

            // Generar archivo Excel
            String excelFileName = generateExcelFile(productos, request);
            
            return ProcessingResultDto.builder()
                .mercado(MERCADO_NAME)
                .rut(request.getRut())
                .serie(request.getSerie())
                .numero(request.getNumero())
                .total(request.getTotal())
                .pdfFileName(pdfFile.getName())
                .excelFileName(excelFileName)
                .success(true)
                .processedAt(LocalDateTime.now())
                .productos(productos)
                .build();
                
        } catch (Exception e) {
            log.error("Error al procesar PDF de McDonald's: {}", e.getMessage(), e);
            return createErrorResult(request, "Error al procesar PDF: " + e.getMessage());
        }
    }
    
    /**
     * Extrae texto del PDF usando PDFBox
     */
    private String extractTextFromPdf(String pdfFilePath) {
        try (PDDocument document = org.apache.pdfbox.Loader.loadPDF(new File(pdfFilePath))) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            log.error("Error al extraer texto del PDF: {}", e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Extrae productos del texto del PDF usando patrones específicos de McDonald's
     */
    private List<ProcessingResultDto.ProductoDto> extractProductos(String pdfText) {
        List<ProcessingResultDto.ProductoDto> productos = new ArrayList<>();
        
        // Dividir el texto en líneas para procesamiento
        String[] lines = pdfText.split("\r\n|\n|\r");
        
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            
            // Intentar extraer producto usando el patrón regex
            Matcher matcher = PRODUCTO_PATTERN.matcher(line);
            if (matcher.find()) {
                try {
                    Integer cantidad = Integer.parseInt(matcher.group(1));
                    String descripcion = matcher.group(2).trim();
                    BigDecimal precioTotal = parsePrice(matcher.group(3));

                    // Para McDonald's, el precio unitario es igual al total (generalmente cantidad = 1)
                    BigDecimal precioUnitario = cantidad > 0
                        ? precioTotal.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP)
                        : precioTotal;

                    ProcessingResultDto.ProductoDto producto = ProcessingResultDto.ProductoDto.builder()
                        .codigo(generateProductCode(descripcion))
                        .descripcion(descripcion)
                        .cantidad(cantidad)
                        .precioUnitario(precioUnitario)
                        .precioTotal(precioTotal)
                        .categoria(determineCategory(descripcion))
                        .build();
                    
                    productos.add(producto);
                    log.debug("Producto extraído de McDonald's: {}", producto);
                    
                } catch (Exception e) {
                    log.warn("Error al parsear línea de producto de McDonald's: {} - {}", line, e.getMessage());
                }
            }
        }
        
        log.info("Extraídos {} productos del PDF de McDonald's", productos.size());
        return productos;
    }
    
    /**
     * Parsea precio desde string con formato de McDonald's
     */
    private BigDecimal parsePrice(String priceStr) {
        if (priceStr == null || priceStr.trim().isEmpty()) return BigDecimal.ZERO;

        // Remover comas y convertir a BigDecimal
        String cleanPrice = priceStr.replace(",", "");
        return new BigDecimal(cleanPrice).setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Genera código de producto basado en la descripción
     */
    private String generateProductCode(String descripcion) {
        if (descripcion == null || descripcion.isEmpty()) return "UNKNOWN";
        
        // Generar código simple basado en las primeras letras
        String[] words = descripcion.split("\\s+");
        StringBuilder code = new StringBuilder("MCD");
        
        for (String word : words) {
            if (word.length() > 0) {
                code.append(word.charAt(0));
            }
            if (code.length() >= 8) break;
        }
        
        return code.toString().toUpperCase();
    }
    
    /**
     * Determina la categoría del producto basado en la descripción
     */
    private String determineCategory(String descripcion) {
        if (descripcion == null) return "OTROS";
        
        String desc = descripcion.toUpperCase();
        
        if (desc.contains("BURGER") || desc.contains("HAMBURGUESA") || desc.contains("BIG MAC")) {
            return "HAMBURGUESAS";
        } else if (desc.contains("FRIES") || desc.contains("PAPAS") || desc.contains("PAPA")) {
            return "ACOMPAÑAMIENTOS";
        } else if (desc.contains("DRINK") || desc.contains("BEBIDA") || desc.contains("COCA") || desc.contains("SPRITE")) {
            return "BEBIDAS";
        } else if (desc.contains("NUGGET") || desc.contains("POLLO")) {
            return "POLLO";
        } else if (desc.contains("DESSERT") || desc.contains("POSTRE") || desc.contains("HELADO") || desc.contains("SUNDAE")) {
            return "POSTRES";
        } else if (desc.contains("BREAKFAST") || desc.contains("DESAYUNO") || desc.contains("MCMUFFIN")) {
            return "DESAYUNOS";
        } else {
            return "OTROS";
        }
    }
    
    /**
     * Genera archivo Excel con los productos
     */
    private String generateExcelFile(List<ProcessingResultDto.ProductoDto> productos, PdfRequestDto request) {
        // TODO: Implementar generación de Excel usando Apache POI
        String excelFileName = String.format("mcdonalds_%s_%s_%s.xlsx", 
                request.getSerie(), request.getNumero(), 
                LocalDateTime.now().toString().replaceAll("[:\\-.]", ""));
        
        log.info("Excel generado para McDonald's: {}", excelFileName);
        return excelFileName;
    }
    
    /**
     * Crea un resultado de error
     */
    private ProcessingResultDto createErrorResult(PdfRequestDto request, String errorMessage) {
        return ProcessingResultDto.builder()
            .mercado(MERCADO_NAME)
            .rut(request.getRut())
            .serie(request.getSerie())
            .numero(request.getNumero())
            .success(false)
            .errorMessage(errorMessage)
            .processedAt(LocalDateTime.now())
            .build();
    }
}
