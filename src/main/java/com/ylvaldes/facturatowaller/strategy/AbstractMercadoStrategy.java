package com.ylvaldes.facturatowaller.strategy;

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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación base abstracta para las estrategias de mercado
 */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractMercadoStrategy implements MercadoProcessingStrategy {

    protected final WebClient webClient;
    protected final ObjectMapper objectMapper;
    protected final MercadoProperties mercadoProperties;
    protected final FileStorageProperties fileStorageProperties;
    protected final MercadoRepository mercadoRepository;
    protected final UrlRepository urlRepository;
    protected final RegistroService registroService;

    // Campo para almacenar los registros procesados
    protected List<RegistroDto> processedRegistros = new ArrayList<>();

    @Override
    public String downloadPdf(PdfRequestDto request) {
        try {
            MercadoProperties.ApiConfig apiConfig = mercadoProperties.getApiConfig(getMercadoName());
            if (apiConfig == null) {
                log.error("No se encontró configuración para el mercado: {}", getMercadoName());
                return null;
            }
            
            String fileName = generateFileName(request);
            String filePath = fileStorageProperties.getPdfPath() + File.separator + fileName;
            
            // Crear directorio si no existe
            createDirectoryIfNotExists(fileStorageProperties.getPdfPath());
            
            // Verificar si el archivo ya existe
            if (Files.exists(Paths.get(filePath))) {
                log.info("PDF ya existe: {}", filePath);
                return filePath;
            }
            
            log.info("Descargando PDF para {} - RUT: {}, Serie: {}, Número: {}", 
                    getMercadoName(), request.getRut(), request.getSerie(), request.getNumero());
            
            // Realizar petición HTTP
            byte[] pdfBytes = performHttpRequest(apiConfig, request);
            
            if (pdfBytes == null || pdfBytes.length == 0) {
                log.error("No se recibieron datos del PDF");
                return null;
            }
            
            // Validar que es un PDF válido
            if (!isValidPdf(pdfBytes)) {
                log.error("Los datos recibidos no corresponden a un PDF válido");
                logResponseContent(pdfBytes);
                return null;
            }
            
            // Guardar archivo
            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                fos.write(pdfBytes);
            }
            
            log.info("PDF descargado exitosamente: {} ({} bytes)", filePath, pdfBytes.length);
            return filePath;
            
        } catch (Exception e) {
            log.error("Error al descargar PDF para {}: {}", getMercadoName(), e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Realiza la petición HTTP según la configuración del mercado
     */
    protected byte[] performHttpRequest(MercadoProperties.ApiConfig apiConfig, PdfRequestDto request) {
        try {
            Duration timeout = Duration.ofMillis(apiConfig.getTimeout());
            
            if ("GET".equalsIgnoreCase(apiConfig.getMethod())) {
                return performGetRequest(apiConfig, request, timeout);
            } else {
                return performPostRequest(apiConfig, request, timeout);
            }
        } catch (Exception e) {
            log.error("Error en petición HTTP: {}", e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Realiza petición POST
     */
    protected byte[] performPostRequest(MercadoProperties.ApiConfig apiConfig, PdfRequestDto request, Duration timeout) {
        String contentType = apiConfig.getContentType() != null ? apiConfig.getContentType() : "application/json";

        if ("application/x-www-form-urlencoded".equals(contentType)) {
            return performFormPostRequest(apiConfig, request, timeout);
        } else {
            return performJsonPostRequest(apiConfig, request, timeout);
        }
    }

    /**
     * Realiza petición POST con JSON
     */
    protected byte[] performJsonPostRequest(MercadoProperties.ApiConfig apiConfig, PdfRequestDto request, Duration timeout) {
        var requestSpec = webClient.post()
                .uri(apiConfig.getUrl())
                .header("Content-Type", "application/json")
                .header("Accept", "application/pdf")
                .bodyValue(request);

        // Agregar headers adicionales si existen
        if (apiConfig.getHeaders() != null) {
            apiConfig.getHeaders().forEach(requestSpec::header);
        }

        return requestSpec
                .retrieve()
                .bodyToMono(byte[].class)
                .timeout(timeout)
                .doOnError(error -> log.error("Error en JSON POST request: {}", error.getMessage()))
                .onErrorReturn(new byte[0])
                .block();
    }

    /**
     * Realiza petición POST con form-urlencoded
     */
    protected byte[] performFormPostRequest(MercadoProperties.ApiConfig apiConfig, PdfRequestDto request, Duration timeout) {
        MultiValueMap<String, String> formData = buildFormDataMap(request);

        log.debug("Enviando form data: {}", formData);

        var requestSpec = webClient.post()
                .uri(apiConfig.getUrl())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/pdf")
                .body(BodyInserters.fromFormData(formData));

        // Agregar headers adicionales si existen
        if (apiConfig.getHeaders() != null) {
            apiConfig.getHeaders().forEach(requestSpec::header);
        }

        return requestSpec
                .retrieve()
                .bodyToMono(byte[].class)
                .timeout(timeout)
                .doOnError(error -> log.error("Error en Form POST request: {}", error.getMessage()))
                .onErrorReturn(new byte[0])
                .block();
    }

    /**
     * Construye los datos del formulario como MultiValueMap para Tata
     */
    protected MultiValueMap<String, String> buildFormDataMap(PdfRequestDto request) {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();

        formData.add("RUT", request.getRut());
        formData.add("TipoCFE", request.getTipoCFE() != null ? request.getTipoCFE() : "101");
        formData.add("Serie", request.getSerie());
        formData.add("Numero", request.getNumero());
        formData.add("Total", String.valueOf(request.getTotal()));
        formData.add("Hash6", request.getCodigoSeguridad());

        log.debug("Form data construido: {}", formData);
        return formData;
    }
    
    /**
     * Realiza petición GET
     */
    protected byte[] performGetRequest(MercadoProperties.ApiConfig apiConfig, PdfRequestDto request, Duration timeout) {
        String url = buildGetUrl(apiConfig.getUrl(), request);
        
        return webClient.get()
                .uri(url)
                .header("Accept", "application/pdf")
                .retrieve()
                .bodyToMono(byte[].class)
                .timeout(timeout)
                .doOnError(error -> log.error("Error en GET request: {}", error.getMessage()))
                .onErrorReturn(new byte[0])
                .block();
    }
    
    /**
     * Construye la URL para peticiones GET
     */
    protected String buildGetUrl(String baseUrl, PdfRequestDto request) {
        return String.format("%s?rut=%s&serie=%s&numero=%s&total=%s&hash6=%s",
                baseUrl, request.getRut(), request.getSerie(), request.getNumero(),
                request.getTotal(), request.getCodigoSeguridad());
    }
    
    /**
     * Genera el nombre del archivo PDF
     */
    protected String generateFileName(PdfRequestDto request) {
        return String.format("%s_%s_%s_%s.pdf",
                request.getRut(),
                request.getTipoCFE() != null ? request.getTipoCFE() : "101",
                request.getSerie(), 
                request.getNumero());
    }
    
    /**
     * Valida que los bytes corresponden a un PDF
     */
    protected boolean isValidPdf(byte[] data) {
        if (data.length < 4) return false;
        
        String header = new String(data, 0, 4);
        return "%PDF".equals(header);
    }
    
    /**
     * Log del contenido de respuesta para debugging
     */
    protected void logResponseContent(byte[] data) {
        if (data.length > 0) {
            String content = new String(data, 0, Math.min(data.length, 500));
            log.debug("Contenido de respuesta (primeros 500 chars): {}", content);
        }
    }
    
    /**
     * Crea directorio si no existe
     */
    protected void createDirectoryIfNotExists(String directoryPath) throws IOException {
        Path path = Paths.get(directoryPath);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
        }
    }
    
    /**
     * Genera archivo Excel con los productos usando Apache POI
     */
    protected String generateExcel(List<ProcessingResultDto.ProductoDto> productos, PdfRequestDto request) {
        try {
            // Crear directorio si no existe
            Path excelDir = Paths.get(fileStorageProperties.getExcelPath());
            Files.createDirectories(excelDir);

            // Generar nombre de archivo con timestamp
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String fileName = String.format("%s_%s_%s_%s_%s.xlsx",
                getMercadoName(), request.getRut(), request.getSerie(), request.getNumero(), timestamp);

            Path excelPath = excelDir.resolve(fileName);

            // Crear workbook de Excel
            try (Workbook workbook = new XSSFWorkbook()) {
                Sheet sheet = workbook.createSheet("Productos " + getMercadoName().toUpperCase());

                // Crear estilos
                CellStyle headerStyle = createHeaderStyle(workbook);
                CellStyle dataStyle = createDataStyle(workbook);
                CellStyle currencyStyle = createCurrencyStyle(workbook);

                // Crear encabezados (columnas originales + descripción completa)
                Row headerRow = sheet.createRow(0);
                String[] headers = {"Moneda", "Categoría", "Descripción", "Descripción Completa", "Beneficiario", "Dirección", "Fecha", "Importe"};

                for (int i = 0; i < headers.length; i++) {
                    Cell cell = headerRow.createCell(i);
                    cell.setCellValue(headers[i]);
                    cell.setCellStyle(headerStyle);
                }

                // Agregar datos de productos (usando estructura original)
                int rowNum = 1;
                for (ProcessingResultDto.ProductoDto producto : productos) {
                    Row row = sheet.createRow(rowNum++);

                    // Columna 0: Moneda
                    Cell monedaCell = row.createCell(0);
                    monedaCell.setCellValue(producto.getMoneda() != null ? producto.getMoneda() : "UYU");
                    monedaCell.setCellStyle(dataStyle);

                    // Columna 1: Categoría
                    Cell categoriaCell = row.createCell(1);
                    categoriaCell.setCellValue(producto.getCategoria());
                    categoriaCell.setCellStyle(dataStyle);

                    // Columna 2: Descripción
                    Cell descripcionCell = row.createCell(2);
                    descripcionCell.setCellValue(producto.getDescripcion());
                    descripcionCell.setCellStyle(dataStyle);

                    // Columna 3: Descripción Completa
                    Cell descripcionCompletaCell = row.createCell(3);
                    descripcionCompletaCell.setCellValue(producto.getDescripcionCompleta() != null ? producto.getDescripcionCompleta() : producto.getDescripcion());
                    descripcionCompletaCell.setCellStyle(dataStyle);

                    // Columna 4: Beneficiario
                    Cell beneficiarioCell = row.createCell(4);
                    beneficiarioCell.setCellValue(producto.getBeneficiario() != null ? producto.getBeneficiario() : getMercadoName().toUpperCase());
                    beneficiarioCell.setCellStyle(dataStyle);

                    // Columna 5: Dirección
                    Cell direccionCell = row.createCell(5);
                    direccionCell.setCellValue(producto.getDireccion() != null ? producto.getDireccion() : "Uruguay");
                    direccionCell.setCellStyle(dataStyle);

                    // Columna 6: Fecha
                    Cell fechaCell = row.createCell(6);
                    fechaCell.setCellValue(producto.getFecha() != null ? producto.getFecha() : LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
                    fechaCell.setCellStyle(dataStyle);

                    // Columna 7: Importe
                    Cell importeCell = row.createCell(7);
                    BigDecimal importe = producto.getImporte() != null ? producto.getImporte() : producto.getPrecioTotal();
                    importeCell.setCellValue(importe != null ? importe.doubleValue() : 0.0);
                    importeCell.setCellStyle(currencyStyle);
                }

                // Agregar fila de totales (usando estructura original)
                if (!productos.isEmpty()) {
                    Row totalRow = sheet.createRow(rowNum + 1);

                    // Columna 0: Moneda total
                    Cell totalMonedaCell = totalRow.createCell(0);
                    totalMonedaCell.setCellValue("UYU");
                    totalMonedaCell.setCellStyle(headerStyle);

                    // Columna 1: Categoría total
                    Cell totalCategoriaCell = totalRow.createCell(1);
                    totalCategoriaCell.setCellValue("TOTAL");
                    totalCategoriaCell.setCellStyle(headerStyle);

                    // Columna 2: Descripción total
                    Cell totalDescripcionCell = totalRow.createCell(2);
                    totalDescripcionCell.setCellValue("TOTAL DE PRODUCTOS: " + productos.size());
                    totalDescripcionCell.setCellStyle(headerStyle);

                    // Columna 3: Descripción Completa total
                    Cell totalDescripcionCompletaCell = totalRow.createCell(3);
                    totalDescripcionCompletaCell.setCellValue("RESUMEN COMPLETO DE COMPRA");
                    totalDescripcionCompletaCell.setCellStyle(headerStyle);

                    // Columna 4: Beneficiario total
                    Cell totalBeneficiarioCell = totalRow.createCell(4);
                    totalBeneficiarioCell.setCellValue(getMercadoName().toUpperCase());
                    totalBeneficiarioCell.setCellStyle(headerStyle);

                    // Columna 5: Dirección total
                    Cell totalDireccionCell = totalRow.createCell(5);
                    totalDireccionCell.setCellValue("Uruguay");
                    totalDireccionCell.setCellStyle(headerStyle);

                    // Columna 6: Fecha total
                    Cell totalFechaCell = totalRow.createCell(6);
                    totalFechaCell.setCellValue(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
                    totalFechaCell.setCellStyle(headerStyle);

                    // Columna 7: Importe total
                    Cell totalImporteCell = totalRow.createCell(7);
                    BigDecimal totalImporte = productos.stream()
                        .map(p -> p.getImporte() != null ? p.getImporte() : (p.getPrecioTotal() != null ? p.getPrecioTotal() : BigDecimal.ZERO))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                    totalImporteCell.setCellValue(totalImporte.doubleValue());
                    totalImporteCell.setCellStyle(currencyStyle);
                }

                // Autoajustar columnas
                for (int i = 0; i < headers.length; i++) {
                    sheet.autoSizeColumn(i);
                }

                // Guardar archivo
                try (FileOutputStream fileOut = new FileOutputStream(excelPath.toFile())) {
                    workbook.write(fileOut);
                }
            }

            log.info("Archivo Excel generado exitosamente: {}", excelPath.toAbsolutePath());
            log.info("Productos en Excel: {}, Ubicación: {}", productos.size(), excelPath.toAbsolutePath());

            return fileName;

        } catch (IOException e) {
            log.error("Error al generar archivo Excel: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Crea estilo para encabezados
     */
    protected CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        return style;
    }

    /**
     * Crea estilo para datos
     */
    protected CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        return style;
    }

    /**
     * Crea estilo para monedas
     */
    protected CellStyle createCurrencyStyle(Workbook workbook) {
        CellStyle style = createDataStyle(workbook);
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("$#,##0.00"));
        return style;
    }

    /**
     * Obtiene los registros procesados para guardar en base de datos
     */
    @Override
    public List<RegistroDto> getProcessedRegistros() {
        return processedRegistros;
    }



    /**
     * Convierte los productos extraídos del PDF a registros en la base de datos
     * Método común para todas las estrategias de mercado
     */
    protected void convertProductosToRegistros(List<ProcessingResultDto.ProductoDto> productos, PdfRequestDto request) {
        if (productos == null || productos.isEmpty()) {
            log.warn("No hay productos para convertir a registros en {}", getMercadoName());
            return;
        }

        try {
            log.info("Iniciando conversión de {} productos a registros para {}", productos.size(), getMercadoName());

            // Buscar el mercado por nombre
            Mercado mercado = mercadoRepository.findByNombreIgnoreCase(getMercadoName())
                .orElseThrow(() -> new RuntimeException("Mercado no encontrado: " + getMercadoName()));

            // Buscar la URL si existe
            Url url = null;
            if (request.getRut() != null && request.getSerie() != null && request.getNumero() != null) {
                try {
                    Long rutLong = Long.parseLong(request.getRut());
                    log.debug("Buscando URL para {}: RUT={}, Serie='{}', Numero='{}'",
                        getMercadoName(), rutLong, request.getSerie(), request.getNumero());

                    url = urlRepository.findByRutAndSerieAndNumero(rutLong, request.getSerie(), request.getNumero())
                        .orElse(null);

                    if (url != null) {
                        log.info("URL encontrada para {}: ID={}, URL={}", getMercadoName(), url.getId(), url.getUrl());
                    } else {
                        log.warn("No se encontró URL para {}: RUT={}, Serie='{}', Numero='{}'",
                            getMercadoName(), rutLong, request.getSerie(), request.getNumero());
                    }
                } catch (NumberFormatException e) {
                    log.warn("Error al convertir RUT '{}' a número en {}: {}", request.getRut(), getMercadoName(), e.getMessage());
                }
            } else {
                log.warn("Datos incompletos para buscar URL en {}: RUT={}, Serie={}, Numero={}",
                    getMercadoName(), request.getRut(), request.getSerie(), request.getNumero());
            }

            // Convertir productos a DTOs de registro
            List<RegistroDto> registroDtos = new ArrayList<>();
            String excelFileName = generateExcelFileName(request); // Generar nombre del archivo Excel

            for (ProcessingResultDto.ProductoDto producto : productos) {
                RegistroDto registroDto = new RegistroDto();

                // Mapear campos básicos (compatibilidad con Excel original)
                registroDto.setImporte(producto.getImporte() != null ? producto.getImporte() : producto.getPrecioTotal());
                registroDto.setMoneda(producto.getMoneda() != null ? producto.getMoneda() : "UYU");
                registroDto.setCategoria(producto.getCategoria() != null ? producto.getCategoria() : "OTROS");
                registroDto.setDescripcion(producto.getDescripcion() != null ? producto.getDescripcion() : "Sin descripción");
                registroDto.setBeneficiario(producto.getBeneficiario() != null ? producto.getBeneficiario() : "FAMILIA");
                registroDto.setDireccion(producto.getDireccion() != null ? producto.getDireccion() : "Uruguay");

                // Mapear campos adicionales del producto
                registroDto.setCodigoProducto(producto.getCodigo());
                registroDto.setDescripcionCompleta(producto.getDescripcionCompleta());
                registroDto.setCantidad(producto.getCantidad());
                registroDto.setPrecioUnitario(producto.getPrecioUnitario());
                registroDto.setPrecioTotal(producto.getPrecioTotal());
                registroDto.setUnidadMedida(producto.getUnidadMedida());

                // Información de procesamiento
                registroDto.setArchivoExcelGenerado(excelFileName);
                registroDto.setFechaProcesamiento(LocalDateTime.now());

                // Convertir fecha de String a LocalDateTime
                if (producto.getFecha() != null && !producto.getFecha().isEmpty()) {
                    try {
                        // Intentar parsear diferentes formatos de fecha
                        LocalDateTime fechaProducto = parseFechaProducto(producto.getFecha());
                        registroDto.setFecha(fechaProducto);
                    } catch (Exception e) {
                        log.warn("Error al parsear fecha '{}' en {}, usando fecha actual: {}",
                            producto.getFecha(), getMercadoName(), e.getMessage());
                        registroDto.setFecha(LocalDateTime.now());
                    }
                } else {
                    registroDto.setFecha(LocalDateTime.now());
                }

                // Asignar relaciones
                if (url != null) {
                    registroDto.setIdUrl(url.getId());
                    log.debug("Asignado ID URL {} al registro del producto: {}", url.getId(), producto.getCodigo());
                } else {
                    log.debug("URL es null, no se asigna ID URL al registro del producto: {}", producto.getCodigo());
                }
                registroDto.setIdMercado(mercado.getId());

                registroDtos.add(registroDto);
            }

            // Guardar registros en lote
            List<Long> savedIds = registroService.createBatch(registroDtos);
            log.info("Guardados {} registros en la base de datos para {}: {}",
                savedIds.size(), getMercadoName(), savedIds);

        } catch (Exception e) {
            log.error("Error al convertir productos a registros para {}: {}", getMercadoName(), e.getMessage(), e);
            // No lanzar excepción para no interrumpir el procesamiento del Excel
        }
    }

    /**
     * Parsea diferentes formatos de fecha que pueden venir del PDF
     */
    protected LocalDateTime parseFechaProducto(String fechaStr) {
        if (fechaStr == null || fechaStr.trim().isEmpty()) {
            return LocalDateTime.now();
        }

        // Limpiar la fecha
        fechaStr = fechaStr.trim();

        // Intentar diferentes formatos
        DateTimeFormatter[] formatters = {
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd")
        };

        for (DateTimeFormatter formatter : formatters) {
            try {
                if (formatter.toString().contains("HH:mm")) {
                    return LocalDateTime.parse(fechaStr, formatter);
                } else {
                    return LocalDate.parse(fechaStr, formatter).atStartOfDay();
                }
            } catch (DateTimeParseException e) {
                // Continuar con el siguiente formato
            }
        }

        // Si no se puede parsear, usar fecha actual
        log.warn("No se pudo parsear la fecha '{}' en {}, usando fecha actual", fechaStr, getMercadoName());
        return LocalDateTime.now();
    }

    /**
     * Método de diagnóstico para verificar datos en la BD
     */
    protected void diagnosticarBusquedaUrl(PdfRequestDto request) {
        try {
            log.info("=== DIAGNÓSTICO BÚSQUEDA URL ===");
            log.info("Request - RUT: '{}', Serie: '{}', Numero: '{}'",
                request.getRut(), request.getSerie(), request.getNumero());

            // Contar total de URLs
            long totalUrls = urlRepository.count();
            log.info("Total URLs en BD: {}", totalUrls);

            if (request.getRut() != null) {
                try {
                    Long rutLong = Long.parseLong(request.getRut());

                    // Buscar mercados con este RUT
                    List<Url> urlsPorRut = urlRepository.findAllByIdMercado_Rut(rutLong);
                    log.info("URLs encontradas para RUT {}: {}", rutLong, urlsPorRut.size());

                    for (Url url : urlsPorRut) {
                        log.info("  - URL ID: {}, Serie: '{}', Numero: '{}'",
                            url.getId(),
                            url.getUrlData() != null ? url.getUrlData().getSerie() : "null",
                            url.getUrlData() != null ? url.getUrlData().getNumero() : "null");
                    }
                } catch (NumberFormatException e) {
                    log.warn("RUT no es numérico: '{}'", request.getRut());
                }
            }
            log.info("=== FIN DIAGNÓSTICO ===");
        } catch (Exception e) {
            log.error("Error en diagnóstico: {}", e.getMessage(), e);
        }
    }

    /**
     * Genera el nombre del archivo Excel basado en la información del request
     */
    protected String generateExcelFileName(PdfRequestDto request) {
        try {
            String mercadoName = getMercadoName().toLowerCase().replace(" ", "_");
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

            if (request.getRut() != null && request.getSerie() != null && request.getNumero() != null) {
                return String.format("%s_%s_%s_%s_%s.xlsx",
                    mercadoName, request.getRut(), request.getSerie(), request.getNumero(), timestamp);
            } else {
                return String.format("%s_%s.xlsx", mercadoName, timestamp);
            }
        } catch (Exception e) {
            log.warn("Error generando nombre de archivo Excel, usando nombre por defecto: {}", e.getMessage());
            return String.format("%s_%s.xlsx", getMercadoName().toLowerCase(),
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
        }
    }

    /**
     * Método abstracto para procesar el PDF específico de cada mercado
     */
    @Override
    public abstract ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request);
}
