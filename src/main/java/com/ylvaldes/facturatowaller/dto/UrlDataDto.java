package com.ylvaldes.facturatowaller.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;


@Getter
@Setter
public class UrlDataDto {

    private Long id;

    @NotNull
    @Size(max = 100)
    private String tipoCFE;

    @NotNull
    @Size(max = 255)
    private String serie;

    @NotNull
    @Size(max = 255)
    private String numero;

    @NotNull
    @JsonFormat(pattern = "dd/MM/yyyy")
    private LocalDate fecha;

    @Size(max = 255)
    private String codigoSeguridad;

    @NotNull(message = "Monto Total es obligatorio")
    @DecimalMin(value = "0.00", inclusive = false, message = "Monto Total debe ser mayor a 0")
    @Digits(integer = 12, fraction = 2, message = "Monto Total debe tener máximo 2 decimales")
    private BigDecimal montoTotal;

}
