package com.ylvaldes.facturatowaller.strategy.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ylvaldes.facturatowaller.config.FileStorageProperties;
import com.ylvaldes.facturatowaller.config.MercadoProperties;
import com.ylvaldes.facturatowaller.domain.Mercado;
import com.ylvaldes.facturatowaller.domain.Url;
import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.dto.RegistroDto;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Estrategia de procesamiento para el mercado Tata
 */
@Slf4j
@Component
public class TataMercadoStrategy extends AbstractMercadoStrategy {
    
    private static final String MERCADO_NAME = "tata";
    private static final String RUT_TATA = "210003270017";

    public TataMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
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
        return RUT_TATA.equals(rut);
    }
    
    @Override
    public ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request) {
        log.info("Procesando PDF de {}: {}",MERCADO_NAME, pdfFilePath);
        
        try {
            // Extraer texto del PDF
            String pdfText = extractTextFromPdf(pdfFilePath);
            if (pdfText == null || pdfText.trim().isEmpty()) {
                return createErrorResult(request, "No se pudo extraer texto del PDF");
            }
            
            // Procesar el texto y extraer productos
            List<ProcessingResultDto.ProductoDto> productos = extractProductos(pdfText);

            // Convertir productos a registros para base de datos
            convertProductosToRegistros(productos, request);

            // Generar archivo Excel
            String excelFileName = generateExcel(productos, request);
            
            return ProcessingResultDto.builder()
                .mercado(getMercadoName())
                .rut(request.getRut())
                .serie(request.getSerie())
                .numero(request.getNumero())
                .total(request.getTotal())
                .pdfFileName(new File(pdfFilePath).getName())
                .excelFileName(excelFileName)
                .success(true)
                .processedAt(LocalDateTime.now())
                .productos(productos)
                .build();
                
        } catch (Exception e) {
            log.error("Error al procesar PDF de {}: {}",MERCADO_NAME, e.getMessage(), e);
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
     * Extrae productos del texto del PDF usando la lógica original de Tata
     */
    private List<ProcessingResultDto.ProductoDto> extractProductos(String pdfText) {
        List<ProcessingResultDto.ProductoDto> productos = new ArrayList<>();

        // Dividir el texto en líneas como en la implementación original
        List<String> lineasPDF = Arrays.asList(pdfText.split("\r\n|\n|\r"));

        // Extraer información general del PDF (como en la implementación original)
        String rutPDF = lineasPDF.size() > 3 ? lineasPDF.get(3) : "";
        String eTicketPDF = lineasPDF.size() > 1 ? lineasPDF.get(1).split(" ")[1] : "";
        String seriePDF = lineasPDF.size() > 9 ? lineasPDF.get(9).trim().split(" ")[0] : "";
        String monedaPDF = lineasPDF.size() > 7 ? lineasPDF.get(7) : "UYU";
        String direccionPDF = lineasPDF.size() > 16 ? lineasPDF.get(16)+", "+lineasPDF.get(15) : "Uruguay";

        // Extraer fecha del boleto (línea específica como en el original)
        String fechaBoleto = extractFechaBoleto(lineasPDF);

        // Extraer código de seguridad
        String codigoSeguridadPDF = extractCodigoSeguridad(lineasPDF);

        // Extraer total a pagar del PDF
        BigDecimal totalPagarPDF = extractTotalPagar(lineasPDF);

        // Extraer descuento Ley 19.210 si existe
        BigDecimal descuentoLey19210 = extractDescuentoLey19210(lineasPDF);

        // Buscar secciones específicas como en la implementación original
        int posInicio = buscarString("MontoCantidad", lineasPDF);
        int posFin = buscarString("TOTALES", lineasPDF);

        if (posInicio == -1 || posFin == -1) {
            log.warn("No se encontraron las secciones 'MontoCantidad' y 'TOTALES' en el PDF de {}", MERCADO_NAME);
            return productos;
        }

        log.info("Procesando productos de {} desde línea {} hasta {}",MERCADO_NAME, posInicio + 1, posFin);

        // Procesar las líneas de productos (entre MontoCantidad y TOTALES)
        List<String> lineasProductos = lineasPDF.subList(posInicio + 1, posFin);

        // Crear datos extra como en la implementación original
        String datosExtra = String.format("RUT: %s, eTicket: %s, Serie: %s, CodSeg: %s, Total: %s",
                rutPDF, eTicketPDF, seriePDF, codigoSeguridadPDF, totalPagarPDF.setScale(2, RoundingMode.HALF_UP).toPlainString());

        for (String lineaProducto : lineasProductos) {
            if (lineaProducto.trim().isEmpty()) continue;

            try {
                ProcessingResultDto.ProductoDto producto = procesarLineaProducto(lineaProducto,
                        monedaPDF, direccionPDF, fechaBoleto, datosExtra, descuentoLey19210,
                        eTicketPDF, seriePDF, codigoSeguridadPDF, totalPagarPDF);
                if (producto != null) {
                    productos.add(producto);
                    log.debug("Producto extraído de {}: {}",MERCADO_NAME, producto);
                }
            } catch (Exception e) {
                log.warn("Error al procesar línea de producto de {}: {} - {}",MERCADO_NAME, lineaProducto, e.getMessage());
            }
        }

        log.info("Extraídos {} productos del PDF de {}",MERCADO_NAME, productos.size());
        return productos;
    }

    /**
     * Busca un string en la lista de líneas (replica UtilesString.buscarString)
     */
    private int buscarString(String searchString, List<String> lineas) {
        for (int i = 0; i < lineas.size(); i++) {
            if (lineas.get(i).contains(searchString)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Procesa una línea de producto usando la lógica original de Tata
     */
    private ProcessingResultDto.ProductoDto procesarLineaProducto(String lineaProducto, String moneda,
            String direccion, String fechaBoleto, String datosExtra, BigDecimal descuentoLey19210,
            String eTicket, String serie, String codigoSeguridad, BigDecimal totalPagarPDF) {
        try {
            log.debug("Procesando línea: {}", lineaProducto);

            // Dividir por espacios como en la implementación original
            String[] partes = lineaProducto.split(" ");
            if (partes.length < 3) return null;

            // Extraer cantidad (penúltimo elemento) - patrón [0-9]{1,2}(\,[0-9]{3})
            String cantidadStr = "";
            Pattern patternCant = Pattern.compile("[0-9]{1,2}(\\,[0-9]{3})", Pattern.CASE_INSENSITIVE);
            Matcher matcherCant = patternCant.matcher("0" + partes[partes.length - 2]);
            if (matcherCant.find()) {
                cantidadStr = matcherCant.group(0).replace(",", ".");
            }

            // Extraer precio original (primer precio encontrado en la línea)
            String precioOriginalStr = "";
            Pattern patternPrecio = Pattern.compile("([0-9]{1,3})*(\\.)*[0-9]{1,3}(\\,[0-9]{2})", Pattern.CASE_INSENSITIVE);
            Matcher matcherPrecio = patternPrecio.matcher(lineaProducto);
            if (matcherPrecio.find()) {
                precioOriginalStr = matcherPrecio.group(0);
                precioOriginalStr = precioOriginalStr.replace(".", "").replace(",", ".");
            }

            // Extraer precio con descuento (último elemento)
            String precioDescuentoStr = "";
            Matcher matcherDescuento = patternPrecio.matcher(partes[partes.length - 1]);
            if (matcherDescuento.find()) {
                precioDescuentoStr = matcherDescuento.group(0);
                precioDescuentoStr = precioDescuentoStr.replace(".", "").replace(",", ".");
            }

            // Extraer descripción (todo lo que está entre los precios)
            String[] descripcionPartes = lineaProducto.split("([0-9]{1,3})*(\\.)*[0-9]{1,3}(\\,[0-9]{2})");
            String descripcion = "";
            if (descripcionPartes.length > 1) {
                descripcion = descripcionPartes[1].trim();
                // Remover los últimos 4 caracteres como en la implementación original
                if (descripcion.length() > 4) {
                    descripcion = descripcion.substring(0, descripcion.length() - 4);
                }
            }

            // Validar que tenemos los datos mínimos
            if (cantidadStr.isEmpty() || precioDescuentoStr.isEmpty() || descripcion.isEmpty()) {
                log.debug("Línea no contiene datos válidos de producto: {}", lineaProducto);
                return null;
            }

            // Convertir a números
            BigDecimal cantidad = new BigDecimal(cantidadStr);
            BigDecimal precioOriginal = precioOriginalStr.isEmpty() ? BigDecimal.ZERO : new BigDecimal(precioOriginalStr);
            BigDecimal precioDescuento = new BigDecimal(precioDescuentoStr);

            // Calcular precio unitario
            BigDecimal precioUnitario = cantidad.compareTo(BigDecimal.ZERO) > 0
                ? precioOriginal.divide(cantidad, 2, RoundingMode.HALF_UP)
                : precioOriginal;

            // Determinar unidad de medida
            String unidadMedida = (cantidad.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) ? "U" : "Kg";

            // Calcular descuento por envases (diferencia entre precio original y con descuento)
            BigDecimal descuentoEnvases = precioOriginal.subtract(precioDescuento);

            // Crear descripción completa como en la implementación original
            String descripcionCompleta = crearDescripcionCompleta(descripcion, cantidad, precioUnitario,
                    precioDescuento, descuentoEnvases, unidadMedida, datosExtra);

            return ProcessingResultDto.ProductoDto.builder()
                .codigo(generateProductCode(descripcion))
                .descripcion(descripcion)
                .descripcionCompleta(descripcionCompleta)
                .cantidad(cantidad.intValue())
                .precioUnitario(precioUnitario.setScale(2, RoundingMode.HALF_UP))
                .precioTotal(precioDescuento.setScale(2, RoundingMode.HALF_UP))
                .categoria(determineCategory(descripcion))
                // Campos para Excel original
                .moneda(moneda)
                .beneficiario("FAMILIA")
                .direccion(direccion)
                .fecha(fechaBoleto) // Fecha del boleto, no fecha actual
                .importe(precioDescuento.negate().setScale(2, RoundingMode.HALF_UP)) // Negativo como en la implementación original
                // Campos adicionales extraídos
                .unidadMedida(unidadMedida)
                .precioSinDescuento(precioOriginal.setScale(2, RoundingMode.HALF_UP))
                .descuentoEnvases(descuentoEnvases.compareTo(BigDecimal.ZERO) > 0 ? descuentoEnvases.setScale(2, RoundingMode.HALF_UP) : null)
                .descuentoLey19210(descuentoLey19210)
                .datosExtra(datosExtra)
                .mercado(MERCADO_NAME.toUpperCase())
                .eTicket(eTicket)
                .serie(serie)
                .codigoSeguridad(codigoSeguridad)
                .totalPagarPDF(totalPagarPDF)
                .build();

        } catch (Exception e) {
            log.warn("Error al procesar línea de producto de {}: {} - {}",MERCADO_NAME, lineaProducto, e.getMessage());
            return null;
        }
    }

    /**
     * Parsea precio desde string
     */
    private BigDecimal parsePrice(String priceStr) {
        if (priceStr == null) return BigDecimal.ZERO;
        return new BigDecimal(priceStr.replace(",", "")).setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Determina la categoría del producto basado en la descripción
     * Usa las mismas categorías que la implementación original de Tata
     */
    private String determineCategory(String descripcion) {
        if (descripcion == null) return "Aceite"; // Categoría por defecto como en el original

        String desc = descripcion.toUpperCase();

        // Categorías basadas en la implementación original de Tata
        if (desc.contains("ACEITE")) {
            return "Aceite";
        } else if (desc.contains("AGUA")) {
            return "Agua";
        } else if (desc.contains("ARROZ")) {
            return "Arroz";
        } else if (desc.contains("AZUCAR") || desc.contains("AZÚCAR")) {
            return "Azucar";
        } else if (desc.contains("BOLSA")) {
            return "Bolsa";
        } else if (desc.contains("CAFE") || desc.contains("CAFÉ")) {
            return "Cafe";
        } else if (desc.contains("CHORIZO")) {
            return "Chorizo";
        } else if (desc.contains("DULCE")) {
            return "Dulces";
        } else if (desc.contains("FIAMBRE")) {
            return "Fiambre";
        } else if (desc.contains("HAMBURGUESA")) {
            return "Hamburguesas";
        } else if (desc.contains("HARINA")) {
            return "Harina";
        } else if (desc.contains("HUEVO")) {
            return "Huevos";
        } else if (desc.contains("JUGO")) {
            return "Jugos";
        } else if (desc.contains("PIZZA")) {
            return "Pizza";
        } else if (desc.contains("QUESO")) {
            return "Quesos";
        } else if (desc.contains("SAL")) {
            return "Sal";
        } else if (desc.contains("VINAGRE")) {
            return "Vinagre";
        } else {
            return "Aceite"; // Categoría por defecto como en el original
        }
    }

    /**
     * Genera código de producto basado en la descripción
     * Usa la misma lógica que la implementación original de Tata
     */
    private String generateProductCode(String descripcion) {
        if (descripcion == null || descripcion.isEmpty()) return MERCADO_NAME.toUpperCase()+"_UNKNOWN";

        // Limpiar la descripción y tomar las primeras palabras
        String cleanDesc = descripcion.replaceAll("[^a-zA-Z0-9\\s]", "").trim();
        String[] words = cleanDesc.split("\\s+");

        StringBuilder code = new StringBuilder(MERCADO_NAME.toUpperCase()+"_");

        // Tomar hasta 3 palabras para el código
        int wordCount = 0;
        for (String word : words) {
            if (word.length() > 0 && wordCount < 3) {
                if (word.length() >= 3) {
                    code.append(word.substring(0, 3));
                } else {
                    code.append(word);
                }
                wordCount++;
            }
        }

        return code.toString().toUpperCase();
    }

    /**
     * Extrae la fecha del boleto del PDF (como en la implementación original)
     */
    private String extractFechaBoleto(List<String> lineasPDF) {
        try {
            int postFechaHora = buscarString("No.Ticket", lineasPDF);
            if (postFechaHora == -1) return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

            if (lineasPDF.size() > postFechaHora + 2 && lineasPDF.get(postFechaHora + 2).contains("Hoja")) {
                postFechaHora = postFechaHora + 20;
            }

            if (lineasPDF.size() > postFechaHora + 1) {
                String lineaFecha = lineasPDF.get(postFechaHora + 1);
                String[] partesFecha = lineaFecha.split("   ");

                if (partesFecha.length > 2) {
                    return partesFecha[2].trim();
                } else if (partesFecha.length > 1) {
                    return partesFecha[1].trim();
                }
            }
        } catch (Exception e) {
            log.warn("Error al extraer fecha del boleto: {}", e.getMessage());
        }

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
    }

    /**
     * Extrae el código de seguridad del PDF
     */
    private String extractCodigoSeguridad(List<String> lineasPDF) {
        try {
            int postCodSeg = buscarString("Cod. de Seguridad:", lineasPDF);
            if (postCodSeg == -1) {
                postCodSeg = buscarString("Código de Seguridad", lineasPDF);
                if (postCodSeg != -1) {
                    return lineasPDF.get(postCodSeg).trim().split("Código")[0].trim();
                }
            } else {
                return lineasPDF.get(postCodSeg).trim().split(":")[1].trim();
            }
        } catch (Exception e) {
            log.warn("Error al extraer código de seguridad: {}", e.getMessage());
        }
        return "";
    }

    /**
     * Extrae el total a pagar del PDF
     */
    private BigDecimal extractTotalPagar(List<String> lineasPDF) {
        try {
            int posTotal = buscarString("Pago total", lineasPDF);
            if (posTotal != -1) {
                String totalStr = lineasPDF.get(posTotal).substring(13).trim();
                totalStr = totalStr.substring(1, totalStr.length()).trim();
                return new BigDecimal(totalStr).setScale(2, RoundingMode.HALF_UP);
            }
        } catch (Exception e) {
            log.warn("Error al extraer total a pagar: {}", e.getMessage());
        }
        return BigDecimal.ZERO;
    }

    /**
     * Extrae el descuento por Ley 19.210 si existe
     */
    private BigDecimal extractDescuentoLey19210(List<String> lineasPDF) {
        try {
            int postLey19 = buscarString("Desc. Ley   19210", lineasPDF);
            if (postLey19 == -1) {
                postLey19 = buscarString("Desc. Ley  19210", lineasPDF);
            }

            if (postLey19 > 0) {
                String lineaLey = lineasPDF.get(postLey19).substring(29).trim();
                int posPeso = lineaLey.indexOf("$");
                if (posPeso != -1) {
                    String descuentoStr = lineaLey.substring(posPeso + 1).trim();
                    return new BigDecimal(descuentoStr).negate().setScale(2, RoundingMode.HALF_UP); // Negativo como en el original
                }
            }
        } catch (Exception e) {
            log.warn("Error al extraer descuento Ley 19.210: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Crea descripción completa como en la implementación original
     */
    private String crearDescripcionCompleta(String descripcion, BigDecimal cantidad, BigDecimal precioUnitario,
            BigDecimal precioDescuento, BigDecimal descuentoEnvases, String unidadMedida, String datosExtra) {

        StringBuilder descripcionCompleta = new StringBuilder();
        descripcionCompleta.append(MERCADO_NAME.toUpperCase()+" - Compra ");
        descripcionCompleta.append(cantidad.toPlainString());
        descripcionCompleta.append(" ").append(unidadMedida).append(" ");
        descripcionCompleta.append(descripcion);
        descripcionCompleta.append(" precio U ").append(precioUnitario.setScale(2, RoundingMode.HALF_UP).toPlainString());
        descripcionCompleta.append(" precio Total ").append(precioDescuento.setScale(2, RoundingMode.HALF_UP).toPlainString());

        if (descuentoEnvases.compareTo(BigDecimal.ZERO) > 0) {
            descripcionCompleta.append(" Descuento de ").append(descuentoEnvases.setScale(2, RoundingMode.HALF_UP).toPlainString());
        }

        descripcionCompleta.append(" - ").append(datosExtra);

        return descripcionCompleta.toString();
    }

    /**
     * Crea un resultado de error
     */
    private ProcessingResultDto createErrorResult(PdfRequestDto request, String errorMessage) {
        return ProcessingResultDto.builder()
            .mercado(getMercadoName())
            .rut(request.getRut())
            .serie(request.getSerie())
            .numero(request.getNumero())
            .success(false)
            .errorMessage(errorMessage)
            .processedAt(LocalDateTime.now())
            .build();
    }


}
