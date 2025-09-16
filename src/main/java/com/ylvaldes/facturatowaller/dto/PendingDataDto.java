package com.ylvaldes.facturatowaller.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para datos pendientes de procesamiento desde la API externa
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingDataDto {
    
    @JsonProperty("nombre")
    private String nombre;
    
    @JsonProperty("rut")
    private Long rut;
    
    @JsonProperty("urlGetTiket")
    private String urlGetTiket;
    
    @JsonProperty("statusUrl")
    private Status statusUrl;
    
    @JsonProperty("idUrl")
    private Long idUrl;
    
    @JsonProperty("tipoCFE")
    private String tipoCFE;
    
    @JsonProperty("serie")
    private String serie;
    
    @JsonProperty("numero")
    private String numero;
    
    @JsonProperty("fecha")
    private String fecha;
    
    @JsonProperty("codigoSeguridad")
    private String codigoSeguridad;
    
    @JsonProperty("montoTotal")
    private Double montoTotal;
    
    /**
     * Convierte a PdfRequestDto para procesamiento
     */
    public PdfRequestDto toPdfRequestDto() {
        return PdfRequestDto.builder()
            .rut(String.valueOf(rut))
            .tipoCFE(tipoCFE)
            .serie(serie)
            .numero(numero)
            .total(String.valueOf(montoTotal))
            .fecha(fecha)
            .codigoSeguridad(codigoSeguridad)
            .build();
    }
}
