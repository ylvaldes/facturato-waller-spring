package com.ylvaldes.facturatowaller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
public class UrlDto {

    private Long id;

    @NotNull
    @Size(max = 1000)
    private String url;

    @NotNull
    private Status status;

    private Long idMercado;

    private Long idUrlData;

}
