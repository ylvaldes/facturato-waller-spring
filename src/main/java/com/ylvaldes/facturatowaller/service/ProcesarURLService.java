package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.dto.MercadoDto;
import com.ylvaldes.facturatowaller.dto.Status;
import com.ylvaldes.facturatowaller.dto.UrlDataDto;
import com.ylvaldes.facturatowaller.dto.UrlDto;
import com.ylvaldes.facturatowaller.dto.UrlFullDto;
import com.ylvaldes.facturatowaller.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * @author YasmaniLedesmaValdez
 * @project telegram-reader
 * @package com.ylvaldes.telegram_reader.service
 * @created 22/4/2023
 * @implNote
 */
@Component
public class ProcesarURLService {

    private final Logger logger = LoggerFactory.getLogger(getClass());
    @Autowired
    UrlService urlService;

    @Autowired
    UrlDataService urlDataService;

    @Autowired
    MercadoService mercadoService;

    public String procesarDatos(String urlInicial) {
        String respuesta = "";
        logger.debug(getClass().getSimpleName() + " - " + Thread.currentThread().getStackTrace()[1].getMethodName() + "- Begin; URL: {}", urlInicial);

        String url = urlInicial.substring(47, urlInicial.length());
        List<String> result = Arrays.asList(url.split("\\s*,\\s*"));
        logger.debug("Dtos Obtenido de la URL: {}", result.toString());

        MercadoDto mercadoDTO = new MercadoDto();
        //Buscamos el Mercado Si no Existe lo Creamos
        try {
            mercadoDTO = mercadoService.getByRut(Long.valueOf(result.getFirst()));
        } catch (NotFoundException e) {
            logger.warn(getClass().getSimpleName() + " - " + Thread.currentThread().getStackTrace()[1].getMethodName() + "NotFoundException: {}", e.getStackTrace());
            mercadoDTO.setRut(Long.valueOf(result.getFirst()));
            mercadoDTO.setNombre(result.getFirst());
            mercadoDTO.setUrlGetTiket("https://cfe.rondanet.com/cgi-bin/Publicacion.cgi");
            mercadoDTO.setId(mercadoService.create(mercadoDTO));
        }

        if (!urlService.urlExists(urlInicial)) {

            try {
                BigDecimal montoTotal = new BigDecimal(result.get(4).toString())
                        .setScale(2, RoundingMode.HALF_UP);
                //Se crean los datos de la URL
                UrlDataDto urlDataDTO = new UrlDataDto();
                urlDataDTO.setTipoCFE(result.get(1));
                urlDataDTO.setSerie(result.get(2));
                urlDataDTO.setNumero(result.get(3));
                urlDataDTO.setMontoTotal(montoTotal);
                // Decodificar la Fecha
                urlDataDTO.setFecha(parseFecha(result.get(5)));
                urlDataDTO.setCodigoSeguridad(result.get(6).substring(0, 6));

                Long idUrlData = urlDataService.create(urlDataDTO);

                //Se crea la URL
                UrlDto urlDTO = new UrlDto();
                urlDTO.setUrl(urlInicial);
                urlDTO.setStatus(Status.NEW);
                urlDTO.setIdUrlData(idUrlData);
                urlDTO.setIdMercado(mercadoDTO.getId());

                Long idUrl = urlService.create(urlDTO);
                respuesta += "[";
                respuesta += "Solicitud: id= " + idUrl;
                respuesta += " ";
                respuesta += " Mercado= " + mercadoDTO.getNombre();
                respuesta += "]";
            } catch (Exception e) {
                logger.error(getClass().getSimpleName() + " - " + Thread.currentThread().getStackTrace()[1].getMethodName() + "Exception: {}", e.getMessage());
                e.getStackTrace();
            }
        } else {
            UrlFullDto urlFullDto = urlService.getByUrl(urlInicial);
            Long idUrl = urlFullDto.getId();
            respuesta += "[";
            respuesta += "Solicitud Existe: id= " + idUrl;
            respuesta += " ";
            respuesta += " Mercado= " + mercadoDTO.getNombre();
            respuesta += " Status= " + urlFullDto.getStatus();
            respuesta += "]";
        }

        logger.debug(getClass().getSimpleName() + " - " + Thread.currentThread().getStackTrace()[1].getMethodName() + "- End; Respuesta: {}", respuesta);

        return respuesta;
    }


    // Formatos de fecha soportados
    private static final List<DateTimeFormatter> FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyyMMdd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
    );
    public static LocalDate parseFecha(String value) {
        String decoded = URLDecoder.decode(value, StandardCharsets.UTF_8);

        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                return LocalDate.parse(decoded, formatter);
            } catch (DateTimeParseException ignored) {
                // seguimos intentando
            }
        }

        throw new IllegalArgumentException("Formato de fecha no soportado: " + value);
    }

}
