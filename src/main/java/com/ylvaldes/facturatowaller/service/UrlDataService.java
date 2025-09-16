package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.domain.UrlData;
import com.ylvaldes.facturatowaller.dto.UrlDataDto;
import com.ylvaldes.facturatowaller.exception.NotFoundException;
import com.ylvaldes.facturatowaller.repository.UrlDataRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

import java.util.List;
/**
 * @author YasmaniLedesmaValdez
 * @project telegram-reader
 * @package com.ylvaldes.telegram_reader.service
 * @created 22/4/2023
 * @implNote
 */

@Service
public class UrlDataService {

    private final UrlDataRepository urlDataRepository;

    public UrlDataService(final UrlDataRepository urlDataRepository) {
        this.urlDataRepository = urlDataRepository;
    }

    public List<UrlDataDto> findAll() {
        final List<UrlData> urlDatas = urlDataRepository.findAll(Sort.by("id"));
        return urlDatas.stream()
                .map((urlData) -> mapToDTO(urlData, new UrlDataDto()))
                .toList();
    }

    public UrlDataDto get(final Long id) {
        return urlDataRepository.findById(id)
                .map(urlData -> mapToDTO(urlData, new UrlDataDto()))
                .orElseThrow(NotFoundException::new);
    }

    public Long create(final UrlDataDto urlDataDTO) {
        final UrlData urlData = new UrlData();
        mapToEntity(urlDataDTO, urlData);
        return urlDataRepository.save(urlData).getId();
    }

    public void update(final Long id, final UrlDataDto urlDataDTO) {
        final UrlData urlData = urlDataRepository.findById(id)
                .orElseThrow(NotFoundException::new);
        mapToEntity(urlDataDTO, urlData);
        urlDataRepository.save(urlData);
    }

    public void delete(final Long id) {
        urlDataRepository.deleteById(id);
    }

    private UrlDataDto mapToDTO(final UrlData urlData, final UrlDataDto urlDataDTO) {
        urlDataDTO.setId(urlData.getId());
        urlDataDTO.setTipoCFE(urlData.getTipoCFE());
        urlDataDTO.setSerie(urlData.getSerie());
        urlDataDTO.setNumero(urlData.getNumero());
        urlDataDTO.setFecha(urlData.getFecha());
        urlDataDTO.setCodigoSeguridad(urlData.getCodigoSeguridad());
        urlDataDTO.setMontoTotal(urlData.getMontoTotal());
        return urlDataDTO;
    }

    private UrlData mapToEntity(final UrlDataDto urlDataDTO, final UrlData urlData) {
        urlData.setTipoCFE(urlDataDTO.getTipoCFE());
        urlData.setSerie(urlDataDTO.getSerie());
        urlData.setNumero(urlDataDTO.getNumero());
        urlData.setFecha(urlDataDTO.getFecha());
        urlData.setCodigoSeguridad(urlDataDTO.getCodigoSeguridad());
        urlData.setMontoTotal(urlDataDTO.getMontoTotal());

        // Establecer campos de auditoría manualmente como fallback
        // si @EnableJpaAuditing no funciona correctamente
        OffsetDateTime now = OffsetDateTime.now();
        if (urlData.getDateCreated() == null) {
            urlData.setDateCreated(now);
        }
        if (urlData.getLastUpdated() == null) {
            urlData.setLastUpdated(now);
        }

        return urlData;
    }

}
