package com.ylvaldes.facturatowaller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Getter
@Setter
public class RegistroDto {

    private Long id;

    @NotNull
    private BigDecimal importe;

    @NotNull
    @Size(max = 255)
    private String moneda;

    @NotNull
    @Size(max = 255)
    private String categoria;

    @NotNull
    private LocalDateTime fecha;

    @NotNull
    @Size(max = 255)
    private String descripcion;

    @NotNull
    @Size(max = 255)
    private String beneficiario;

    @NotNull
    @Size(max = 255)
    private String direccion;

    private Long idUrl;

    private Long idMercado;

    // Campos adicionales agregados en v1.1.0
    @Size(max = 100)
    private String codigoProducto;

    private String descripcionCompleta;

    private Integer cantidad;

    private BigDecimal precioUnitario;

    private BigDecimal precioTotal;

    @Size(max = 20)
    private String unidadMedida;

    @Size(max = 255)
    private String archivoExcelGenerado;

    private LocalDateTime fechaProcesamiento;

}
