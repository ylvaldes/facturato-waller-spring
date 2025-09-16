package com.ylvaldes.facturatowaller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;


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
    private String fecha;

    @Size(max = 255)
    private String codigoSeguridad;

    @NotNull
    private Double montoTotal;

}
