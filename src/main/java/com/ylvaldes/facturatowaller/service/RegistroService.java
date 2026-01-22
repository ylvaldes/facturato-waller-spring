package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.domain.Mercado;
import com.ylvaldes.facturatowaller.domain.Registro;
import com.ylvaldes.facturatowaller.domain.Url;
import com.ylvaldes.facturatowaller.dto.RegistroDto;
import com.ylvaldes.facturatowaller.exception.NotFoundException;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.RegistroRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

import java.util.List;
import java.util.ArrayList;


@Service
public class RegistroService {

    private final RegistroRepository registroRepository;
    private final UrlRepository urlRepository;
    private final MercadoRepository mercadoRepository;

    public RegistroService(final RegistroRepository registroRepository,
                           final UrlRepository urlRepository, final MercadoRepository mercadoRepository) {
        this.registroRepository = registroRepository;
        this.urlRepository = urlRepository;
        this.mercadoRepository = mercadoRepository;
    }

    public List<RegistroDto> findAll() {
        final List<Registro> registros = registroRepository.findAll(Sort.by("id"));
        return registros.stream()
                .map((registro) -> mapToDTO(registro, new RegistroDto()))
                .toList();
    }

    public RegistroDto get(final Long id) {
        return registroRepository.findById(id)
                .map(registro -> mapToDTO(registro, new RegistroDto()))
                .orElseThrow(NotFoundException::new);
    }

    public Long create(final RegistroDto registroDTO) {
        final Registro registro = new Registro();
        mapToEntity(registroDTO, registro);
        return registroRepository.save(registro).getId();
    }

    /**
     * Crea múltiples registros en lote
     */
    public List<Long> createBatch(final List<RegistroDto> registroDTOs) {
        List<Long> savedIds = new ArrayList<>();

        for (RegistroDto registroDTO : registroDTOs) {
            try {
                final Registro registro = new Registro();
                mapToEntity(registroDTO, registro);
                Long savedId = registroRepository.save(registro).getId();
                savedIds.add(savedId);
            } catch (Exception e) {
                // Log error but continue with other records
                System.err.println("Error saving registro: " + e.getMessage());
            }
        }

        return savedIds;
    }

    public void update(final Long id, final RegistroDto registroDTO) {
        final Registro registro = registroRepository.findById(id)
                .orElseThrow(NotFoundException::new);
        mapToEntity(registroDTO, registro);
        registroRepository.save(registro);
    }

    public void delete(final Long id) {
        registroRepository.deleteById(id);
    }

    private RegistroDto mapToDTO(final Registro registro, final RegistroDto registroDTO) {
        registroDTO.setId(registro.getId());
        registroDTO.setImporte(registro.getImporte());
        registroDTO.setMoneda(registro.getMoneda());
        registroDTO.setCategoria(registro.getCategoria());
        registroDTO.setFecha(registro.getFecha());
        registroDTO.setDescripcion(registro.getDescripcion());
        registroDTO.setBeneficiario(registro.getBeneficiario());
        registroDTO.setDireccion(registro.getDireccion());
        registroDTO.setIdUrl(registro.getIdUrl() == null ? null : registro.getIdUrl().getId());
        registroDTO.setIdMercado(registro.getIdMercado() == null ? null : registro.getIdMercado().getId());

        // Mapear campos adicionales v1.1.0
        registroDTO.setCodigoProducto(registro.getCodigoProducto());
        registroDTO.setDescripcionCompleta(registro.getDescripcionCompleta());
        registroDTO.setCantidad(registro.getCantidad());
        registroDTO.setPrecioUnitario(registro.getPrecioUnitario());
        registroDTO.setPrecioTotal(registro.getPrecioTotal());
        registroDTO.setUnidadMedida(registro.getUnidadMedida());
        registroDTO.setArchivoExcelGenerado(registro.getArchivoExcelGenerado());
        registroDTO.setFechaProcesamiento(registro.getFechaProcesamiento());

        return registroDTO;
    }

    private Registro mapToEntity(final RegistroDto registroDTO, final Registro registro) {
        registro.setImporte(registroDTO.getImporte());
        registro.setMoneda(registroDTO.getMoneda());
        registro.setCategoria(registroDTO.getCategoria());
        registro.setFecha(registroDTO.getFecha());
        registro.setDescripcion(registroDTO.getDescripcion());
        registro.setBeneficiario(registroDTO.getBeneficiario());
        registro.setDireccion(registroDTO.getDireccion());

        // Mapear campos adicionales v1.1.0
        registro.setCodigoProducto(registroDTO.getCodigoProducto());
        registro.setDescripcionCompleta(registroDTO.getDescripcionCompleta());
        registro.setCantidad(registroDTO.getCantidad());
        registro.setPrecioUnitario(registroDTO.getPrecioUnitario());
        registro.setPrecioTotal(registroDTO.getPrecioTotal());
        registro.setUnidadMedida(registroDTO.getUnidadMedida());
        registro.setArchivoExcelGenerado(registroDTO.getArchivoExcelGenerado());
        registro.setFechaProcesamiento(registroDTO.getFechaProcesamiento());
        final Url idUrl = registroDTO.getIdUrl() == null ? null : urlRepository.findById(registroDTO.getIdUrl())
                .orElseThrow(() -> new NotFoundException("idUrl not found"));
        registro.setIdUrl(idUrl);
        final Mercado idMercado = registroDTO.getIdMercado() == null ? null : mercadoRepository.findById(registroDTO.getIdMercado())
                .orElseThrow(() -> new NotFoundException("idMercado not found"));
        registro.setIdMercado(idMercado);

        // Establecer campos de auditoría manualmente como fallback
        // si @EnableJpaAuditing no funciona correctamente
        OffsetDateTime now = OffsetDateTime.now();
        if (registro.getDateCreated() == null) {
            registro.setDateCreated(now);
        }
        if (registro.getLastUpdated() == null) {
            registro.setLastUpdated(now);
        }

        return registro;
    }

}
