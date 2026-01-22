package com.ylvaldes.facturatowaller.service;


import com.ylvaldes.facturatowaller.domain.Mercado;
import com.ylvaldes.facturatowaller.domain.Url;
import com.ylvaldes.facturatowaller.domain.UrlData;
import com.ylvaldes.facturatowaller.dto.PendingDataDto;
import com.ylvaldes.facturatowaller.dto.Status;
import com.ylvaldes.facturatowaller.dto.UrlDto;
import com.ylvaldes.facturatowaller.dto.UrlFullDto;
import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.exception.NotFoundException;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.UrlDataRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author YasmaniLedesmaValdez
 * @project telegram-reader
 * @package com.ylvaldes.telegram_reader.service
 * @created 22/4/2023
 * @implNote
 */
@Service
public class UrlService {
    @Autowired
    MercadoService mercadoService;
    @Autowired
    UrlDataService urlDataService;

    private final UrlRepository urlRepository;
    private final MercadoRepository mercadoRepository;
    private final UrlDataRepository urlDataRepository;

    public UrlService(final UrlRepository urlRepository, final MercadoRepository mercadoRepository,
                      final UrlDataRepository urlDataRepository) {
        this.urlRepository = urlRepository;
        this.mercadoRepository = mercadoRepository;
        this.urlDataRepository = urlDataRepository;
    }

    public List<UrlFullDto> findAll() {
        final List<Url> urls = urlRepository.findAll(Sort.by("id"));
        return urls.stream()
                .map((url) -> mapToDTOFull(url, new UrlFullDto()))
                .toList();
    }
    public UrlFullDto findByRutAndSerieAndNumero(Long mercadoRut, String UrlDataSerie, String UrlDataNumero) {
        final Url url = urlRepository.findByIdMercado_RutAndUrlData_SerieAndUrlData_Numero(mercadoRut, UrlDataSerie, UrlDataNumero);
        return mapToDTOFull(url, new UrlFullDto());
    }

    public List<UrlFullDto> findAllNew() {
        final List<Url> urls = urlRepository.findAllByStatus(Status.NEW);
        return urls.stream()
                .map((url) -> mapToDTOFull(url, new UrlFullDto()))
                .toList();
    }

    public List<PendingDataDto> findPendingData() {
        List<PendingDataDto> resp=new ArrayList<>();
        PendingDataDto pendingDataResponse;
        List<UrlFullDto> list = findAllNew();
        for (UrlFullDto url : list
        ) {
            pendingDataResponse=new PendingDataDto();
            pendingDataResponse.setRut(url.getMercado().getRut());
            pendingDataResponse.setTipoCFE(url.getUrlData().getTipoCFE());
            pendingDataResponse.setSerie(url.getUrlData().getSerie());
            pendingDataResponse.setNumero(url.getUrlData().getNumero());
            pendingDataResponse.setMontoTotal(url.getUrlData().getMontoTotal());
            pendingDataResponse.setFecha(url.getUrlData().getFecha());
            pendingDataResponse.setCodigoSeguridad(url.getUrlData().getCodigoSeguridad());
            pendingDataResponse.setNombre(url.getMercado().getNombre());
            pendingDataResponse.setStatusUrl(url.getStatus());
            pendingDataResponse.setUrlGetTiket(url.getMercado().getUrlGetTiket());
            pendingDataResponse.setIdUrl(url.getId());
            resp.add(pendingDataResponse);
        }
        return resp;
    }

    public UrlFullDto get(final Long id) {
        return urlRepository.findById(id)
                .map(url -> mapToDTOFull(url, new UrlFullDto()))
                .orElseThrow(NotFoundException::new);
    }

    public Long create(final UrlDto urlDTO) {
        final Url url = new Url();
        mapToEntity(urlDTO, url);
        return urlRepository.save(url).getId();
    }

    public void update(final Long id, final UrlDto urlDTO) {
        final Url url = urlRepository.findById(id)
                .orElseThrow(NotFoundException::new);
        mapToEntity(urlDTO, url);
        urlRepository.save(url);
    }
    public boolean changeStatus(final Long id, Status status) {
        return urlRepository.findById(id)
                .map(url -> {
                    url.setStatus(status);
                    urlRepository.save(url);
                    return true;
                })
                .orElse(false);
    }

    public void delete(final Long id) {
        urlRepository.deleteById(id);
    }

    private UrlDto mapToDTO(final Url url, final UrlDto urlDTO) {
        urlDTO.setId(url.getId());
        urlDTO.setUrl(url.getUrl());
        urlDTO.setStatus(url.getStatus());
        urlDTO.setIdMercado(url.getIdMercado() == null ? null : url.getIdMercado().getId());
        urlDTO.setIdUrlData(url.getUrlData() == null ? null : url.getUrlData().getId());
        return urlDTO;
    }

    private UrlFullDto mapToDTOFull(final Url url, final UrlFullDto urlDTO) {
        urlDTO.setId(url.getId());
        urlDTO.setUrl(url.getUrl());
        urlDTO.setStatus(url.getStatus());
        urlDTO.setMercado(url.getIdMercado() == null ? null : mercadoService.get(url.getIdMercado().getId()));
        urlDTO.setUrlData(url.getUrlData() == null ? null : urlDataService.get(url.getUrlData().getId()));
        return urlDTO;
    }

    private Url mapToEntity(final UrlDto urlDTO, final Url url) {
        url.setUrl(urlDTO.getUrl());
        url.setStatus(urlDTO.getStatus());
        final Mercado idMercado = urlDTO.getIdMercado() == null ? null : mercadoRepository.findById(urlDTO.getIdMercado())
                .orElseThrow(() -> new NotFoundException("idMercado not found"));
        url.setIdMercado(idMercado);
        final UrlData idUrlData = urlDTO.getIdUrlData() == null ? null : urlDataRepository.findById(urlDTO.getIdUrlData())
                .orElseThrow(() -> new NotFoundException("idUrlData not found"));
        url.setUrlData(idUrlData);
        return url;
    }

    public boolean urlExists(final String url) {
        return urlRepository.existsByUrlIgnoreCase(url);
    }
    public UrlFullDto getByUrl(final  String url) {
        return urlRepository.findByUrl(url)
                .map(url2 -> mapToDTOFull(url2, new UrlFullDto()))
                .orElseThrow(NotFoundException::new);
    }

    /**
     * Busca URLs pendientes por RUT del mercado
     */
    @Transactional(readOnly = true)
    public List<PdfRequestDto> findPendingRequestsByMercadoRut(Long rut) {
        List<Url> urls = urlRepository.findAllByStatusAndIdMercado_RutWithRelations(Status.NEW, rut);
        return urls.stream()
                .map(this::convertToPdfRequestDto)
                .toList();
    }

    /**
     * Busca URLs pendientes por nombre del mercado
     */
    @Transactional(readOnly = true)
    public List<PdfRequestDto> findPendingRequestsByMercadoNombre(String nombre) {
        List<Url> urls = urlRepository.findAllByStatusAndIdMercado_NombreWithRelations(Status.NEW, nombre);
        return urls.stream()
                .map(this::convertToPdfRequestDto)
                .toList();
    }

    /**
     * Busca todas las URLs pendientes
     */
    @Transactional(readOnly = true)
    public List<PdfRequestDto> findAllPendingRequests() {
        List<Url> urls = urlRepository.findAllByStatusWithRelations(Status.NEW);
        return urls.stream()
                .map(this::convertToPdfRequestDto)
                .toList();
    }

    /**
     * Convierte una entidad Url a PdfRequestDto
     */
    private PdfRequestDto convertToPdfRequestDto(Url url) {
        UrlData urlData = url.getUrlData();
        Mercado mercado = url.getIdMercado();

        return PdfRequestDto.builder()
                .rut(mercado.getRut().toString())
                .tipoCFE(urlData.getTipoCFE())
                .serie(urlData.getSerie())
                .numero(urlData.getNumero())
                .total(urlData.getMontoTotal() != null ? urlData.getMontoTotal() : BigDecimal.ZERO)
                .fecha(urlData.getFecha())
                .codigoSeguridad(urlData.getCodigoSeguridad())
                .build();
    }

}
