package com.ylvaldes.facturatowaller.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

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

    @NotBlank(message = "Serie es obligatoria")
    @JsonProperty("serie")
    private String serie;

    @NotBlank(message = "Número es obligatorio")
    @JsonProperty("numero")
    private String numero;

    @JsonProperty("fecha")
    @JsonFormat(pattern = "dd/MM/yyyy")
    private LocalDate fecha;

    @NotBlank(message = "Código de seguridad es obligatorio")
    @JsonProperty("codigoSeguridad")
    private String codigoSeguridad;

    @NotNull(message = "Monto Total es obligatorio")
    @DecimalMin(value = "0.00", inclusive = false, message = "Monto Total debe ser mayor a 0")
    @Digits(integer = 12, fraction = 2, message = "Monto Total debe tener máximo 2 decimales")
    @JsonProperty("montoTotal")
    private BigDecimal montoTotal;
    
    /**
     * Convierte a PdfRequestDto para procesamiento
     */
    public PdfRequestDto toPdfRequestDto() {
        return PdfRequestDto.builder()
            .rut(String.valueOf(rut))
            .tipoCFE(tipoCFE)
            .serie(serie)
            .numero(numero)
            .total(montoTotal)
            .fecha(fecha)
            .codigoSeguridad(codigoSeguridad)
            .build();
    }
}
