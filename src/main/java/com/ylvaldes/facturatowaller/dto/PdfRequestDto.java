package com.ylvaldes.facturatowaller.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para las peticiones de descarga de PDF
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PdfRequestDto {
    
    @NotBlank(message = "RUT es obligatorio")
    @Pattern(regexp = "\\d{12}", message = "RUT debe tener 12 dígitos")
    @JsonProperty("rut")
    private String rut;
    
    @JsonProperty("tipoCFE")
    private String tipoCFE;
    
    @NotBlank(message = "Serie es obligatoria")
    @JsonProperty("serie")
    private String serie;
    
    @NotBlank(message = "Número es obligatorio")
    @JsonProperty("numero")
    private String numero;
    
    @NotBlank(message = "Total es obligatorio")
    @JsonProperty("total")
    private String total;
    
    @JsonProperty("fecha")
    private String fecha;
    
    @NotBlank(message = "Código de seguridad es obligatorio")
    @JsonProperty("codigoSeguridad")
    private String codigoSeguridad;
    
    @JsonProperty("hash6")
    private String hash6;
    
    /**
     * Constructor para compatibilidad con código existente
     */
    public PdfRequestDto(String rut, String serie, String numero, String total, String codigoSeguridad) {
        this.rut = rut;
        this.serie = serie;
        this.numero = numero;
        this.total = total;
        this.codigoSeguridad = codigoSeguridad;
        this.hash6 = codigoSeguridad;
        this.tipoCFE = "101"; // Valor por defecto
    }
    
    /**
     * Constructor con fecha
     */
    public PdfRequestDto(String rut, String serie, String numero, String total, String fecha, String codigoSeguridad) {
        this(rut, serie, numero, total, codigoSeguridad);
        this.fecha = fecha;
    }
    
    /**
     * Setter personalizado para mantener sincronización
     */
    public void setCodigoSeguridad(String codigoSeguridad) {
        this.codigoSeguridad = codigoSeguridad;
        this.hash6 = codigoSeguridad;
    }
    
    /**
     * Setter personalizado para mantener sincronización
     */
    public void setHash6(String hash6) {
        this.hash6 = hash6;
        this.codigoSeguridad = hash6;
    }
}
