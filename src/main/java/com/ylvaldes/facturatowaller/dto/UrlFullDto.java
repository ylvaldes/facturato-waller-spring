package com.ylvaldes.facturatowaller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * DTO completo para URL con datos de Mercado y UrlData
 */
@Getter
@Setter
public class UrlFullDto {

    private Long id;

    @NotNull
    @Size(max = 1000)
    private String url;

    @NotNull
    private Status status;

    private MercadoDto mercado;

    private UrlDataDto urlData;
}
