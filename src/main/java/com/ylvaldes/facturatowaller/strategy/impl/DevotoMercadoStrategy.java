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
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Estrategia de procesamiento para el mercado Devoto
 * Nota: Devoto usa el mismo RUT que Disco pero tiene formato diferente
 */
@Slf4j
@Component
public class DevotoMercadoStrategy extends AbstractMercadoStrategy {
    
    private static final String MERCADO_NAME = "devoto";
    private static final String RUT_DEVOTO = "214844360018"; // Mismo RUT que Disco
    
    // Patrones regex específicos para Devoto
    private static final Pattern PRECIO_PATTERN = Pattern.compile(
        "([0-9]{1,3})*(\\.)*(\\,)*[0-9]{1,3}(\\,[0-9]{2})", Pattern.CASE_INSENSITIVE
    );
    
    public DevotoMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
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
        // Devoto usa el mismo RUT que Disco, pero se diferencia por el contenido del PDF
        // En un escenario real, se podría usar algún identificador adicional
        return RUT_DEVOTO.equals(rut);
    }
    
    @Override
    public ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request) {
        log.info("Procesando PDF de Devoto: {}", pdfFilePath);
        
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
            
            log.debug("Texto extraído del PDF de Devoto (primeros 500 chars): {}", 
                     pdfText.length() > 500 ? pdfText.substring(0, 500) + "..." : pdfText);
            
            // Verificar si es realmente un PDF de Devoto
            if (!isDevotoPdf(pdfText)) {
                log.warn("El PDF no parece ser de Devoto, podría ser de Disco");
                // En un caso real, podrías delegar a DiscoMercadoStrategy
            }
            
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
            log.error("Error al procesar PDF de Devoto: {}", e.getMessage(), e);
            return createErrorResult(request, "Error al procesar PDF: " + e.getMessage());
        }
    }
    
    /**
     * Verifica si el PDF es de Devoto basándose en el contenido
     */
    private boolean isDevotoPdf(String pdfText) {
        // Buscar indicadores específicos de Devoto
        return pdfText.contains("DEVOTO") || 
               pdfText.contains("devoto") ||
               pdfText.contains("Devoto");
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
     * Extrae productos del texto del PDF usando patrones específicos de Devoto
     */
    private List<ProcessingResultDto.ProductoDto> extractProductos(String pdfText) {
        List<ProcessingResultDto.ProductoDto> productos = new ArrayList<>();
        
        // Dividir el texto en líneas para procesamiento
        List<String> lineas = Arrays.asList(pdfText.split("\r\n|\n|\r"));
        
        // Buscar sección de productos (similar a Disco pero con variaciones)
        int posInicio = findStringPosition("Artículo", lineas);
        if (posInicio == -1) {
            posInicio = findStringPosition("Producto", lineas);
        }
        if (posInicio == -1) {
            posInicio = findStringPosition("Descripción", lineas);
        }
        
        int posFin = findStringPosition("TOTAL", lineas);
        if (posFin == -1) {
            posFin = findStringPosition("Subtotal", lineas);
        }
        
        if (posInicio == -1 || posFin == -1) {
            log.warn("No se encontraron las secciones de productos en el PDF de Devoto");
            return productos;
        }
        
        // Procesar líneas de productos
        List<String> lineasProductos = lineas.subList(posInicio + 1, posFin);
        
        for (String linea : lineasProductos) {
            linea = linea.trim();
            if (linea.isEmpty() || isHeaderLine(linea)) continue;
            
            ProcessingResultDto.ProductoDto producto = parseProductLine(linea);
            if (producto != null) {
                productos.add(producto);
                log.debug("Producto extraído de Devoto: {}", producto);
            }
        }
        
        log.info("Extraídos {} productos del PDF de Devoto", productos.size());
        return productos;
    }
    
    /**
     * Verifica si una línea es un encabezado
     */
    private boolean isHeaderLine(String linea) {
        String lineaUpper = linea.toUpperCase();
        return lineaUpper.contains("CANTIDAD") || 
               lineaUpper.contains("PRECIO") || 
               lineaUpper.contains("TOTAL") ||
               lineaUpper.contains("DESCRIPCION") ||
               lineaUpper.contains("ARTICULO");
    }
    
    /**
     * Parsea una línea de producto específica de Devoto
     */
    private ProcessingResultDto.ProductoDto parseProductLine(String linea) {
        try {
            // Devoto tiene un formato similar a Disco pero con algunas diferencias
            String[] partes = linea.split("\\s+");
            if (partes.length < 3) return null;
            
            // Buscar precios usando el patrón regex
            List<String> precios = new ArrayList<>();
            StringBuilder descripcionBuilder = new StringBuilder();
            String cantidadStr = null;
            
            for (String parte : partes) {
                if (PRECIO_PATTERN.matcher(parte).matches()) {
                    precios.add(parte);
                } else if (isInteger(parte) && cantidadStr == null && precios.isEmpty()) {
                    cantidadStr = parte;
                } else if (cantidadStr != null || precios.isEmpty()) {
                    if (descripcionBuilder.length() > 0) {
                        descripcionBuilder.append(" ");
                    }
                    descripcionBuilder.append(parte);
                }
            }
            
            if (descripcionBuilder.length() == 0) {
                return null;
            }
            
            String descripcion = descripcionBuilder.toString().trim();
            Integer cantidad = cantidadStr != null ? Integer.parseInt(cantidadStr) : 1;

            BigDecimal precioUnitario = BigDecimal.ZERO;
            BigDecimal precioTotal = BigDecimal.ZERO;

            if (precios.size() >= 2) {
                precioUnitario = parsePrice(precios.get(0));
                precioTotal = parsePrice(precios.get(1));
            } else if (precios.size() == 1) {
                precioTotal = parsePrice(precios.get(0));
                precioUnitario = cantidad > 0 ? precioTotal.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP) : precioTotal;
            }

            return ProcessingResultDto.ProductoDto.builder()
                .codigo(generateProductCode(descripcion))
                .descripcion(descripcion)
                .cantidad(cantidad)
                .precioUnitario(precioUnitario)
                .precioTotal(precioTotal)
                .categoria(determineCategory(descripcion))
                .build();
                
        } catch (Exception e) {
            log.warn("Error al parsear línea de producto de Devoto: {} - {}", linea, e.getMessage());
            return null;
        }
    }
    
    /**
     * Busca la posición de un string en la lista de líneas
     */
    private int findStringPosition(String searchString, List<String> lineas) {
        for (int i = 0; i < lineas.size(); i++) {
            if (lineas.get(i).contains(searchString)) {
                return i;
            }
        }
        return -1;
    }
    
    /**
     * Verifica si un string es un entero
     */
    private boolean isInteger(String str) {
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    /**
     * Parsea precio desde string con formato uruguayo
     */
    private BigDecimal parsePrice(String priceStr) {
        if (priceStr == null || priceStr.trim().isEmpty()) return BigDecimal.ZERO;

        // Formato uruguayo: usar coma como separador decimal
        String cleanPrice = priceStr.replace(".", "").replace(",", ".");
        return new BigDecimal(cleanPrice).setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Genera código de producto basado en la descripción
     */
    private String generateProductCode(String descripcion) {
        if (descripcion == null || descripcion.isEmpty()) return "UNKNOWN";
        
        String[] words = descripcion.split("\\s+");
        StringBuilder code = new StringBuilder("DEV");
        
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
        
        if (desc.contains("CARNE") || desc.contains("POLLO") || desc.contains("PESCADO") || desc.contains("CERDO")) {
            return "CARNES";
        } else if (desc.contains("LECHE") || desc.contains("QUESO") || desc.contains("YOGUR") || desc.contains("MANTECA")) {
            return "LACTEOS";
        } else if (desc.contains("PAN") || desc.contains("GALLETA") || desc.contains("PASTA") || desc.contains("FIDEOS")) {
            return "PANADERIA";
        } else if (desc.contains("FRUTA") || desc.contains("VERDURA") || desc.contains("VEGETAL") || desc.contains("BANANA") || desc.contains("MANZANA")) {
            return "FRUTAS_VERDURAS";
        } else if (desc.contains("LIMPIEZA") || desc.contains("DETERGENTE") || desc.contains("JABON") || desc.contains("SHAMPOO")) {
            return "LIMPIEZA";
        } else if (desc.contains("BEBIDA") || desc.contains("AGUA") || desc.contains("JUGO") || desc.contains("GASEOSA")) {
            return "BEBIDAS";
        } else {
            return "OTROS";
        }
    }
    
    /**
     * Genera archivo Excel con los productos
     */
    private String generateExcelFile(List<ProcessingResultDto.ProductoDto> productos, PdfRequestDto request) {
        // TODO: Implementar generación de Excel usando Apache POI
        String excelFileName = String.format("devoto_%s_%s_%s.xlsx", 
                request.getSerie(), request.getNumero(), 
                LocalDateTime.now().toString().replaceAll("[:\\-.]", ""));
        
        log.info("Excel generado para Devoto: {}", excelFileName);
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
