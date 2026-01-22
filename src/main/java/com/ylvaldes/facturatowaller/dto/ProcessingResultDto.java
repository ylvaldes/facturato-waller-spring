package com.ylvaldes.facturatowaller.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO para el resultado del procesamiento de PDFs
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessingResultDto {
    
    private String mercado;
    private String rut;
    private String serie;
    private String numero;
    private BigDecimal total;
    private String pdfFileName;
    private String pdfBase64;      // PDF en formato Base64 para almacenamiento
    private String excelFileName;
    private boolean success;
    private String errorMessage;
    private LocalDateTime processedAt;
    private long processingTimeMs;
    private List<ProductoDto> productos;
    
    /**
     * DTO para productos extraídos del PDF
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductoDto {
        // Campos básicos
        private String codigo;
        private String descripcion;
        private String descripcionCompleta; // Nueva columna con datos extras
        private Integer cantidad;
        private BigDecimal precioUnitario;
        private BigDecimal precioTotal;
        private String categoria;

        // Campos para compatibilidad con Excel original
        private String moneda;        // Columna 0 del Excel original
        private String beneficiario;  // Columna 3 del Excel original
        private String direccion;     // Columna 4 del Excel original
        private String fecha;         // Columna 5 del Excel original (fecha del boleto)
        private BigDecimal importe;       // Columna 6 del Excel original (mismo que precioTotal)

        // Campos adicionales extraídos de Tata
        private String unidadMedida;     // "Kg", "U", "Lt", etc.
        private BigDecimal precioSinDescuento; // Precio original antes de descuentos
        private BigDecimal descuentoEnvases;   // Descuento por envases si aplica
        private BigDecimal descuentoLey19210;  // Descuento por Ley 19.210 si aplica
        private String datosExtra;         // Información adicional del producto
        private String mercado;            // Nombre del mercado
        private String eTicket;            // Número de e-ticket
        private String serie;              // Serie del comprobante
        private String codigoSeguridad;    // Código de seguridad
        private BigDecimal totalPagarPDF;      // Total a pagar del PDF
    }
}
