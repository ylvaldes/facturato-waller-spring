package com.ylvaldes.facturatowaller.strategy.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ylvaldes.facturatowaller.config.FileStorageProperties;
import com.ylvaldes.facturatowaller.config.MercadoProperties;
import com.ylvaldes.facturatowaller.config.ScanntechProperties;
import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import com.ylvaldes.facturatowaller.service.RegistroService;
import com.ylvaldes.facturatowaller.strategy.AbstractMercadoStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Estrategia para procesar facturas de mercados que usan ScanTech
 * ScanTech es un sistema utilizado por múltiples mercados como Devoto, Disco, Tienda Inglesa, etc.
 */
@Slf4j
public abstract class ScanntechMercadoStrategy extends AbstractMercadoStrategy {

    @Autowired
    private ScanntechProperties scanntechProperties;

    @Autowired
    private RestTemplate restTemplate;

    public ScanntechMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
                                   MercadoProperties mercadoProperties, FileStorageProperties fileStorageProperties,
                                   MercadoRepository mercadoRepository, UrlRepository urlRepository,
                                   RegistroService registroService) {
        super(webClient, objectMapper, mercadoProperties, fileStorageProperties,
              mercadoRepository, urlRepository, registroService);
    }

    @Override
    public abstract String getMercadoName();

    @Override
    public abstract boolean canProcess(String rut);

    public boolean canHandle(PdfRequestDto request) {
        return canProcess(request.getRut());
    }

    @Override
    public String downloadPdf(PdfRequestDto request) {
        // Descargar PDF real de ScanTech
        return downloadPdfFromScanntech(request);
    }

    @Override
    public ProcessingResultDto processPdf(String filePath, PdfRequestDto request) {
        log.info("Procesando PDF de ScanTech: {}", filePath);

        try {
            // Determinar el mercado específico basado en el RUT
            String mercadoEspecifico = scanntechProperties.getMercadoByRut(request.getRut());
            log.info("Mercado específico detectado: {}", mercadoEspecifico);

            // Extraer texto del PDF
            String pdfText = extractTextFromPdf(filePath);

            if (pdfText == null || pdfText.trim().isEmpty()) {
                return createErrorResult(request, "No se pudo extraer texto del PDF de ScanTech");
            }

            log.debug("Texto extraído del PDF:\n{}", pdfText);

            // Procesar productos usando la lógica específica de ScanTech
            List<ProcessingResultDto.ProductoDto> productos = extractProductosScanntech(pdfText, request, mercadoEspecifico);

            if (productos.isEmpty()) {
                log.warn("No se encontraron productos en el PDF de ScanTech");
            }

            // Convertir productos a registros para base de datos
            convertProductosToRegistros(productos, request);

            // Generar Excel
            String excelPath = generateExcel(productos, request);

            // Leer PDF como Base64 para almacenamiento futuro
            String pdfBase64 = readPdfAsBase64(filePath);

            return ProcessingResultDto.builder()
                .mercado(mercadoEspecifico)
                .rut(request.getRut())
                .serie(request.getSerie())
                .numero(request.getNumero())
                .total(request.getTotal())
                .pdfFileName(filePath)
                .pdfBase64(pdfBase64)
                .excelFileName(excelPath)
                .productos(productos)
                .processedAt(LocalDateTime.now())
                .success(true)
                .build();

        } catch (Exception e) {
            log.error("Error al procesar PDF de ScanTech: {}", e.getMessage(), e);
            return createErrorResult(request, "Error al procesar PDF de ScanTech: " + e.getMessage());
        }
    }

    /**
     * Lee el PDF y lo convierte a Base64 para almacenamiento
     */
    private String readPdfAsBase64(String filePath) {
        try {
            byte[] pdfBytes = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(filePath));
            return java.util.Base64.getEncoder().encodeToString(pdfBytes);
        } catch (IOException e) {
            log.warn("No se pudo leer el PDF como Base64: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Descarga el PDF real desde ScanTech
     * Proceso:
     * 1. Primero hace GET para cargar la página y obtener cookies de sesión
     * 2. Luego hace POST con el formulario para obtener el PDF
     *
     * Para Postman:
     * - Paso 1: GET a la URL para obtener la página
     * - Paso 2: POST a la misma URL con body x-www-form-urlencoded: pdf=Visualizar como PDF
     */
    private String downloadPdfFromScanntech(PdfRequestDto request) {
        try {
            DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            String fecha = request.getFecha().format(format);
            String codigoSeguridad = request.getCodigoSeguridad() != null ? request.getCodigoSeguridad() : "";

            // Formatear el total sin decimales si termina en .0
            String total = String.valueOf(request.getTotal());
            if (total != null && total.endsWith(".0")) {
                total = total.substring(0, total.length() - 2);
            }

            // Construir URL de consulta (sin codificar)
            String consultaUrl = scanntechProperties.buildConsultaUrl(
                request.getRut(),
                request.getTipoCFE() != null ? request.getTipoCFE() : "101",
                request.getSerie(),
                request.getNumero(),
                total,
                fecha,
                codigoSeguridad
            );

            log.info("Descargando PDF de ScanTech URL: {}", consultaUrl);

            // Paso 1: Hacer GET para cargar la página y obtener cookies
            HttpHeaders getHeaders = new HttpHeaders();
            getHeaders.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            getHeaders.set("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");

            HttpEntity<String> getEntity = new HttpEntity<>(getHeaders);

            ResponseEntity<String> getResponse = restTemplate.exchange(
                consultaUrl,
                HttpMethod.GET,
                getEntity,
                String.class
            );

            // Extraer cookies de la respuesta GET
            List<String> cookies = getResponse.getHeaders().get("Set-Cookie");
            String cookieHeader = cookies != null ? String.join("; ", cookies) : "";

            log.debug("GET response status: {}, cookies: {}", getResponse.getStatusCode(), cookieHeader);

            // Paso 2: Hacer POST para obtener el PDF
            HttpHeaders postHeaders = new HttpHeaders();
            postHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            postHeaders.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            postHeaders.set("Accept", "application/pdf,*/*");
            postHeaders.set("Referer", consultaUrl);
            if (!cookieHeader.isEmpty()) {
                postHeaders.set("Cookie", cookieHeader);
            }

            // El formulario envía "pdf=Visualizar como PDF"
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("pdf", "Visualizar como PDF");

            HttpEntity<MultiValueMap<String, String>> postEntity = new HttpEntity<>(formData, postHeaders);

            ResponseEntity<byte[]> postResponse = restTemplate.exchange(
                consultaUrl,
                HttpMethod.POST,
                postEntity,
                byte[].class
            );

            log.debug("POST response status: {}", postResponse.getStatusCode());

            if (postResponse.getStatusCode().is2xxSuccessful() && postResponse.getBody() != null) {
                byte[] pdfBytes = postResponse.getBody();

                // Verificar que es un PDF válido (empieza con %PDF)
                if (pdfBytes.length > 4 && pdfBytes[0] == '%' && pdfBytes[1] == 'P' && pdfBytes[2] == 'D' && pdfBytes[3] == 'F') {
                    // Guardar el PDF
                    String fileName = generateFileName(request);
                    String filePath = fileStorageProperties.getPdfPath() + File.separator + fileName;

                    createDirectoryIfNotExists(fileStorageProperties.getPdfPath());

                    try (FileOutputStream fos = new FileOutputStream(filePath)) {
                        fos.write(pdfBytes);
                    }

                    log.info("PDF de ScanTech guardado en: {} ({} bytes)", filePath, pdfBytes.length);
                    return filePath;
                } else {
                    // La respuesta no es un PDF válido
                    String responseStr = new String(pdfBytes, StandardCharsets.UTF_8);
                    log.error("La respuesta de ScanTech no es un PDF válido. Primeros 500 caracteres: {}",
                        responseStr.substring(0, Math.min(500, responseStr.length())));
                    return null;
                }
            } else {
                log.error("Error al descargar PDF de ScanTech: {}", postResponse.getStatusCode());
                return null;
            }

        } catch (Exception e) {
            log.error("Error al descargar PDF de ScanTech: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Extrae productos del texto del PDF usando la lógica original de ScanTech
     */
    private List<ProcessingResultDto.ProductoDto> extractProductosScanntech(String pdfText, PdfRequestDto request, String mercadoEspecifico) {
        List<ProcessingResultDto.ProductoDto> productos = new ArrayList<>();
        
        try {
            // Dividir el texto en líneas como en la implementación original
            List<String> lineasPDF = Arrays.asList(pdfText.split("\r\n|\n|\r"));
            
            // Extraer información general del PDF (como en la implementación original)
            String rutPDF = extractFromLine(lineasPDF, 1, ":", 1);
            String eTicketPDF = extractFromLine(lineasPDF, 5, " ", 2);
            String seriePDF = extractFromLine(lineasPDF, 5, " ", 1);
            String monedaPDF = "UYU";
            String direccionPDF = lineasPDF.size() > 2 ? lineasPDF.get(2) : "Uruguay";
            
            // Extraer fecha del PDF (línea 8)
            String fechaPDF = lineasPDF.size() > 8 ? lineasPDF.get(8) : 
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
            
            // Extraer código de seguridad
            String codigoSeguridadPDF = extractCodigoSeguridadScanntech(lineasPDF);
            
            // Extraer total a pagar
            BigDecimal totalPagarPDF = extractTotalPagarScanntech(lineasPDF);
            
            // Extraer descuento Ley 19.210 si existe
            BigDecimal descuentoLey19210 = extractDescuentoLey19210Scanntech(lineasPDF, request.getRut());
            
            // Buscar secciones de productos (entre "Cajero:" y "TOTAL:")
            int posInicio = buscarStringEnLineas("Cajero:", lineasPDF);
            int posFin = buscarStringEnLineas("TOTAL:", lineasPDF);
            
            if (posInicio == -1 || posFin == -1) {
                log.warn("No se encontraron las secciones 'Cajero:' y 'TOTAL:' en el PDF de ScanTech");
                return productos;
            }
            
            log.info("Procesando productos de ScanTech desde línea {} hasta {}", posInicio + 1, posFin);
            
            // Procesar las líneas de productos
            List<String> lineasProductos = lineasPDF.subList(posInicio + 1, posFin);
            
            // Crear datos extra como en la implementación original
            String datosExtra = String.format("RUT: %s, eTicket: %s, Serie: %s, CodSeg: %s, Total: %s",
                    rutPDF, eTicketPDF, seriePDF, codigoSeguridadPDF, totalPagarPDF);
            
            productos = procesarLineasProductosScanntech(lineasProductos, monedaPDF, direccionPDF, 
                    fechaPDF, datosExtra, descuentoLey19210, mercadoEspecifico);
            
        } catch (Exception e) {
            log.error("Error al extraer productos de ScanTech: {}", e.getMessage(), e);
        }
        
        return productos;
    }

    /**
     * Procesa las líneas de productos usando la lógica original de ScanTech
     */
    private List<ProcessingResultDto.ProductoDto> procesarLineasProductosScanntech(List<String> lineasProductos,
            String moneda, String direccion, String fechaPDF, String datosExtra, BigDecimal descuentoLey19210, String mercadoEspecifico) {

        List<ProcessingResultDto.ProductoDto> productos = new ArrayList<>();
        Pattern patternSegElemento =  Pattern.compile(
                "\\((\\d{1,3}(?:,\\d{3})?)\\s*X\\s*(\\d{1,3}(?:,\\d{2}))\\)"
        );

        int paso = 0;
        for (int i = 0; i < lineasProductos.size(); i += paso) {
            try {
                String lineaActual = lineasProductos.get(i);
                String lineaSiguiente = (i + 1 < lineasProductos.size()) ? lineasProductos.get(i + 1) : "";

                log.info("Procesando línea de ScanTech: {}", lineaActual);

                Matcher matcherSegElemento = patternSegElemento.matcher(lineaSiguiente);

                String cantidad = "";
                String precioXUnidad = "";
                String descripcion = "";
                BigDecimal cantProducto = BigDecimal.ZERO;
                BigDecimal precioUnitario = BigDecimal.ZERO;
                BigDecimal precioTotalProducto = BigDecimal.ZERO;

                String[] partes = lineaActual.split(" ");

                if (matcherSegElemento.find()) {
                    // Producto con cantidad específica (formato: (cantidad X precio))
                    paso = 2;
                    cantidad = matcherSegElemento.group(1);
                    precioXUnidad = matcherSegElemento.group(2).replace(".", "").replace(",", ".");
                } else {
                    // Producto unitario
                    paso = 1;
                    cantidad = "1";
                }

                cantProducto = new BigDecimal(cantidad.replace(".", "").replace(",", "."));

                // Descripción del producto (todo excepto el último elemento que es el precio)
                descripcion = lineaActual.substring(0, lineaActual.length() - partes[partes.length - 1].length()).trim();

                // Precio original del producto (último elemento de la línea)
                String precioOriginal = partes[partes.length - 1].replace(".", "").replace(",", ".");
                if (cantidad.equals("1")) {
                    precioXUnidad = precioOriginal;
                }

                precioUnitario = new BigDecimal(precioXUnidad);
                precioTotalProducto = precioUnitario.multiply(cantProducto)
                        .setScale(2, RoundingMode.HALF_UP);

                log.info("ScanTech - Cantidad: {}, Precio Unitario: {}, Precio Total: {}, Descripción: {}",
                        cantidad, precioUnitario, precioTotalProducto, descripcion);

                // Determinar unidad de medida
                String unidadMedida = (cantProducto.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) ? "U" : "Kg";

                // Crear descripción completa como en la implementación original
                String descripcionCompleta = crearDescripcionCompletaScanntech(descripcion, cantProducto,
                        precioUnitario, precioTotalProducto, unidadMedida, datosExtra, mercadoEspecifico);

                ProcessingResultDto.ProductoDto producto = ProcessingResultDto.ProductoDto.builder()
                    .codigo(generateProductCodeScanntech(descripcion, mercadoEspecifico))
                    .descripcion(descripcion)
                    .descripcionCompleta(descripcionCompleta)
                    .cantidad(cantProducto.intValue())
                    .precioUnitario(precioUnitario)
                    .precioTotal(precioTotalProducto)
                    .categoria(determineCategory(descripcion))
                    // Campos para Excel original
                    .moneda(moneda)
                    .beneficiario(mercadoEspecifico.toUpperCase())
                    .direccion(direccion)
                    .fecha(fechaPDF)
                    .importe(precioTotalProducto.negate()) // Negativo como en la implementación original
                    // Campos adicionales
                    .unidadMedida(unidadMedida)
                    .precioSinDescuento(precioTotalProducto) // En ScanTech no hay descuentos por producto
                    .descuentoEnvases(null)
                    .descuentoLey19210(descuentoLey19210)
                    .datosExtra(datosExtra)
                    .mercado(mercadoEspecifico)
                    .build();

                productos.add(producto);

            } catch (Exception e) {
                log.warn("Error al procesar línea de producto de ScanTech: {} - {}",
                        (i < lineasProductos.size() ? lineasProductos.get(i) : ""), e.getMessage());
                paso = 1; // Continuar con la siguiente línea
            }
        }

        return productos;
    }

    /**
     * Extrae información de una línea específica del PDF
     */
    private String extractFromLine(List<String> lineas, int lineIndex, String separator, int partIndex) {
        try {
            if (lineas.size() > lineIndex) {
                String[] partes = lineas.get(lineIndex).split(separator);
                if (partes.length > partIndex) {
                    return partes[partIndex].trim();
                }
            }
        } catch (Exception e) {
            log.warn("Error al extraer información de línea {}: {}", lineIndex, e.getMessage());
        }
        return "";
    }

    /**
     * Extrae el código de seguridad del PDF de ScanTech
     */
    private String extractCodigoSeguridadScanntech(List<String> lineasPDF) {
        try {
            int postCodSeg = buscarStringEnLineas("Codigo de seguridad:", lineasPDF);
            if (postCodSeg != -1) {
                return lineasPDF.get(postCodSeg).trim().split(":")[1].trim();
            }
        } catch (Exception e) {
            log.warn("Error al extraer código de seguridad de ScanTech: {}", e.getMessage());
        }
        return "";
    }

    /**
     * Extrae el total a pagar del PDF de ScanTech
     */
    private BigDecimal extractTotalPagarScanntech(List<String> lineasPDF) {
        try {
            int posTotal = buscarStringEnLineas("TOTAL:", lineasPDF);
            if (posTotal != -1) {
                String totalStr = lineasPDF.get(posTotal).substring(13).trim().replace(",", "");
                return new BigDecimal(totalStr);
            }
        } catch (Exception e) {
            log.warn("Error al extraer total a pagar de ScanTech: {}", e.getMessage());
        }
        return BigDecimal.ZERO;
    }

    /**
     * Extrae el descuento por Ley 19.210 si existe (específico por RUT)
     */
    private BigDecimal extractDescuentoLey19210Scanntech(List<String> lineasPDF, String rut) {
        try {
            String idLey19 = scanntechProperties.getLey19210Id(rut);
            int postLey19 = buscarStringEnLineas(idLey19, lineasPDF);

            if (postLey19 > 0) {
                String lineaLey = lineasPDF.get(postLey19).substring(7).trim();
                return new BigDecimal(lineaLey);
            }
        } catch (Exception e) {
            log.warn("Error al extraer descuento Ley 19.210 de ScanTech: {}", e.getMessage());
        }
        return BigDecimal.ZERO;
    }

    /**
     * Busca una cadena en una lista de líneas y retorna el índice
     */
    private int buscarStringEnLineas(String buscar, List<String> lineas) {
        for (int i = 0; i < lineas.size(); i++) {
            if (lineas.get(i).contains(buscar)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Crea descripción completa como en la implementación original de ScanTech
     */
    private String crearDescripcionCompletaScanntech(String descripcion, BigDecimal cantidad, BigDecimal precioUnitario,
                                                     BigDecimal precioTotal, String unidadMedida, String datosExtra, String mercado) {

        StringBuilder descripcionCompleta = new StringBuilder();
        descripcionCompleta.append(mercado.toUpperCase()).append(" - Compra ");
        descripcionCompleta.append(cantidad.toPlainString());
        descripcionCompleta.append(" ").append(unidadMedida).append(" ");
        descripcionCompleta.append(descripcion);
        descripcionCompleta.append(" precio U ").append(precioUnitario.setScale(2, RoundingMode.HALF_UP).toPlainString());
        descripcionCompleta.append(" precio Total ").append(precioTotal.setScale(2, RoundingMode.HALF_UP).toPlainString());
        descripcionCompleta.append(" - ").append(datosExtra);

        return descripcionCompleta.toString();
    }

    /**
     * Genera código de producto específico para ScanTech
     */
    private String generateProductCodeScanntech(String descripcion, String mercado) {
        if (descripcion == null || descripcion.isEmpty()) return mercado.toUpperCase() + "_UNKNOWN";

        // Limpiar la descripción y tomar las primeras palabras
        String cleanDesc = descripcion.replaceAll("[^a-zA-Z0-9\\s]", "").trim();
        String[] words = cleanDesc.split("\\s+");

        StringBuilder code = new StringBuilder(mercado.toUpperCase() + "_");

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
     * Crea un resultado de error
     */
    private ProcessingResultDto createErrorResult(PdfRequestDto request, String errorMessage) {
        return ProcessingResultDto.builder()
            .mercado("ScanTech")
            .rut(request.getRut())
            .serie(request.getSerie())
            .numero(request.getNumero())
            .total(request.getTotal())
            .success(false)
            .errorMessage(errorMessage)
            .processedAt(LocalDateTime.now())
            .productos(new ArrayList<>())
            .build();
    }

    /**
     * Extrae texto del archivo PDF usando PDFBox
     */
    private String extractTextFromPdf(String filePath) {
        try (PDDocument document = org.apache.pdfbox.Loader.loadPDF(new File(filePath))) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            log.error("Error al extraer texto del PDF de ScanTech: {}", e.getMessage(), e);
            return null;
        }
    }



    /**
     * Determina la categoría del producto basado en su descripción
     */
    protected String determineCategory(String descripcion) {
        if (descripcion == null) return "General";

        String desc = descripcion.toLowerCase();

        // Categorías generales para ScanTech
        if (desc.contains("aceite") || desc.contains("oliva")) return "Aceites";
        if (desc.contains("agua") || desc.contains("bebida") || desc.contains("gaseosa")) return "Bebidas";
        if (desc.contains("arroz") || desc.contains("fideos") || desc.contains("pasta")) return "Cereales";
        if (desc.contains("azucar") || desc.contains("endulzante")) return "Endulzantes";
        if (desc.contains("cafe") || desc.contains("té") || desc.contains("mate")) return "Infusiones";
        if (desc.contains("leche") || desc.contains("yogur") || desc.contains("queso")) return "Lácteos";
        if (desc.contains("pan") || desc.contains("galleta") || desc.contains("bizcocho")) return "Panificados";
        if (desc.contains("carne") || desc.contains("pollo") || desc.contains("pescado")) return "Carnes";
        if (desc.contains("fruta") || desc.contains("verdura") || desc.contains("vegetal")) return "Frutas y Verduras";
        if (desc.contains("limpieza") || desc.contains("detergente") || desc.contains("jabón")) return "Limpieza";
        if (desc.contains("shampoo") || desc.contains("crema") || desc.contains("pasta dental")) return "Higiene Personal";

        return "General";
    }
}
