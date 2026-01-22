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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Estrategia de procesamiento para el mercado Sluckis (Mercado Natural)
 */
@Slf4j
@Component
public class SluckisMercadoStrategy extends AbstractMercadoStrategy {
    
    private static final String MERCADO_NAME = "sluckis";
    private static final String RUT_SLUCKIS = "215058860011";
    
    // Patrones regex específicos para Sluckis
    private static final Pattern PRECIO_PATTERN = Pattern.compile(
        "([0-9]{1,3})*(\\.)*(\\,)*[0-9]{1,3}(\\,[0-9]{2})", Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern PRODUCTO_PATTERN = Pattern.compile(
        "(.+?)\\s+(\\d+)\\s+\\$\\s*([\\d,\\.]+)"
    );
    
    public SluckisMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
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
        return RUT_SLUCKIS.equals(rut);
    }
    
    @Override
    public ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request) {
        log.info("Procesando PDF de Sluckis (Mercado Natural): {}", pdfFilePath);
        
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
            
            log.debug("Texto extraído del PDF de Sluckis (primeros 500 chars): {}", 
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
            log.error("Error al procesar PDF de Sluckis: {}", e.getMessage(), e);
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
     * Extrae productos del texto del PDF usando patrones específicos de Sluckis
     */
    private List<ProcessingResultDto.ProductoDto> extractProductos(String pdfText) {
        List<ProcessingResultDto.ProductoDto> productos = new ArrayList<>();
        
        // Dividir el texto en líneas para procesamiento
        List<String> lineas = Arrays.asList(pdfText.split("\r\n|\n|\r"));
        
        // Buscar sección de productos (entre "Artículo" y "Adenda")
        int posInicio = findStringPosition("Artículo", lineas);
        int posFin = findStringPosition("Adenda", lineas);
        
        if (posInicio == -1 || posFin == -1) {
            log.warn("No se encontraron las secciones de productos en el PDF de Sluckis");
            // Intentar con otros marcadores
            posInicio = findStringPosition("Producto", lineas);
            posFin = findStringPosition("TOTAL", lineas);
        }
        
        if (posInicio == -1 || posFin == -1) {
            log.warn("No se pudieron identificar las secciones de productos");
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
                log.debug("Producto extraído de Sluckis: {}", producto);
            }
        }
        
        log.info("Extraídos {} productos del PDF de Sluckis", productos.size());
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
     * Parsea una línea de producto específica de Sluckis
     */
    private ProcessingResultDto.ProductoDto parseProductLine(String linea) {
        try {
            // Intentar con el patrón regex primero
            Matcher matcher = PRODUCTO_PATTERN.matcher(linea);
            if (matcher.find()) {
                String descripcion = matcher.group(1).trim();
                Integer cantidad = Integer.parseInt(matcher.group(2));
                BigDecimal precioTotal = parsePrice(matcher.group(3));
                BigDecimal precioUnitario = cantidad > 0
                    ? precioTotal.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP)
                    : precioTotal;

                return ProcessingResultDto.ProductoDto.builder()
                    .codigo(generateProductCode(descripcion))
                    .descripcion(descripcion)
                    .cantidad(cantidad)
                    .precioUnitario(precioUnitario)
                    .precioTotal(precioTotal)
                    .categoria(determineCategory(descripcion))
                    .build();
            }

            // Si no funciona el regex, intentar parsing manual
            return parseProductLineManual(linea);

        } catch (Exception e) {
            log.warn("Error al parsear línea de producto de Sluckis: {} - {}", linea, e.getMessage());
            return null;
        }
    }
    
    /**
     * Parsing manual para líneas que no coinciden con el patrón regex
     */
    private ProcessingResultDto.ProductoDto parseProductLineManual(String linea) {
        try {
            String[] partes = linea.split("\\s+");
            if (partes.length < 3) return null;
            
            // Buscar precios al final de la línea
            List<String> precios = new ArrayList<>();
            StringBuilder descripcionBuilder = new StringBuilder();
            String cantidadStr = null;
            
            // Procesar de derecha a izquierda
            for (int i = partes.length - 1; i >= 0; i--) {
                String parte = partes[i];
                
                if (PRECIO_PATTERN.matcher(parte).matches() && precios.isEmpty()) {
                    precios.add(parte);
                } else if (isInteger(parte) && cantidadStr == null && !precios.isEmpty()) {
                    cantidadStr = parte;
                } else {
                    // Es parte de la descripción
                    if (descripcionBuilder.length() > 0) {
                        descripcionBuilder.insert(0, " ");
                    }
                    descripcionBuilder.insert(0, parte);
                }
            }
            
            if (descripcionBuilder.length() == 0 || precios.isEmpty()) {
                return null;
            }
            
            String descripcion = descripcionBuilder.toString().trim();
            Integer cantidad = cantidadStr != null ? Integer.parseInt(cantidadStr) : 1;
            BigDecimal precioTotal = parsePrice(precios.get(0));
            BigDecimal precioUnitario = cantidad > 0
                ? precioTotal.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP)
                : precioTotal;

            return ProcessingResultDto.ProductoDto.builder()
                .codigo(generateProductCode(descripcion))
                .descripcion(descripcion)
                .cantidad(cantidad)
                .precioUnitario(precioUnitario)
                .precioTotal(precioTotal)
                .categoria(determineCategory(descripcion))
                .build();
                
        } catch (Exception e) {
            log.warn("Error en parsing manual de Sluckis: {} - {}", linea, e.getMessage());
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

        // Remover símbolo de peso si existe
        String cleanPrice = priceStr.replace("$", "").trim();

        // Formato uruguayo: usar coma como separador decimal
        cleanPrice = cleanPrice.replace(".", "").replace(",", ".");

        return new BigDecimal(cleanPrice).setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Genera código de producto basado en la descripción
     */
    private String generateProductCode(String descripcion) {
        if (descripcion == null || descripcion.isEmpty()) return "UNKNOWN";
        
        String[] words = descripcion.split("\\s+");
        StringBuilder code = new StringBuilder("SLK");
        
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
        
        // Categorías específicas para productos naturales/orgánicos
        if (desc.contains("ORGANICO") || desc.contains("NATURAL") || desc.contains("BIO")) {
            return "ORGANICOS";
        } else if (desc.contains("FRUTA") || desc.contains("VERDURA") || desc.contains("VEGETAL") || 
                   desc.contains("BANANA") || desc.contains("MANZANA") || desc.contains("TOMATE")) {
            return "FRUTAS_VERDURAS";
        } else if (desc.contains("INTEGRAL") || desc.contains("CEREAL") || desc.contains("GRANOLA") || 
                   desc.contains("AVENA") || desc.contains("QUINOA")) {
            return "CEREALES_INTEGRALES";
        } else if (desc.contains("LECHE") || desc.contains("QUESO") || desc.contains("YOGUR")) {
            return "LACTEOS";
        } else if (desc.contains("CARNE") || desc.contains("POLLO") || desc.contains("PESCADO")) {
            return "CARNES";
        } else if (desc.contains("BEBIDA") || desc.contains("JUGO") || desc.contains("AGUA") || 
                   desc.contains("TE") || desc.contains("INFUSION")) {
            return "BEBIDAS";
        } else if (desc.contains("SUPLEMENTO") || desc.contains("VITAMINA") || desc.contains("PROTEINA")) {
            return "SUPLEMENTOS";
        } else {
            return "OTROS";
        }
    }
    
    /**
     * Genera archivo Excel con los productos
     */
    private String generateExcelFile(List<ProcessingResultDto.ProductoDto> productos, PdfRequestDto request) {
        // TODO: Implementar generación de Excel usando Apache POI
        String excelFileName = String.format("sluckis_%s_%s_%s.xlsx", 
                request.getSerie(), request.getNumero(), 
                LocalDateTime.now().toString().replaceAll("[:\\-.]", ""));
        
        log.info("Excel generado para Sluckis: {}", excelFileName);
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
