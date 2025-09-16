package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.domain.Mercado;
import com.ylvaldes.facturatowaller.dto.MercadoDto;
import com.ylvaldes.facturatowaller.exception.NotFoundException;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author YasmaniLedesmaValdez
 * @project telegram-reader
 * @package com.ylvaldes.telegram_reader.service
 * @created 22/4/2023
 * @implNote
 */
@Service
public class MercadoService {

    private final MercadoRepository mercadoRepository;

    public MercadoService(final MercadoRepository mercadoRepository) {
        this.mercadoRepository = mercadoRepository;
    }

    public List<MercadoDto> findAll() {
        final List<Mercado> mercados = mercadoRepository.findAll(Sort.by("id"));
        return mercados.stream()
                .map((mercado) -> mapToDTO(mercado, new MercadoDto()))
                .toList();
    }

    public MercadoDto get(final Long id) {
        return mercadoRepository.findById(id)
                .map(mercado -> mapToDTO(mercado, new MercadoDto()))
                .orElseThrow(NotFoundException::new);
    }

    public Long create(final MercadoDto mercadoDTO) {
        final Mercado mercado = new Mercado();
        mapToEntity(mercadoDTO, mercado);
        return mercadoRepository.save(mercado).getId();
    }

    public void update(final Long id, final MercadoDto mercadoDTO) {
        final Mercado mercado = mercadoRepository.findById(id)
                .orElseThrow(NotFoundException::new);
        mapToEntity(mercadoDTO, mercado);
        mercadoRepository.save(mercado);
    }

    public void delete(final Long id) {
        mercadoRepository.deleteById(id);
    }

    private MercadoDto mapToDTO(final Mercado mercado, final MercadoDto mercadoDTO) {
        mercadoDTO.setId(mercado.getId());
        mercadoDTO.setNombre(mercado.getNombre());
        mercadoDTO.setRut(mercado.getRut());
        mercadoDTO.setDescripcion(mercado.getDescripcion());
        mercadoDTO.setUrlGetTiket(mercado.getUrlGetTiket());
        return mercadoDTO;
    }

    private Mercado mapToEntity(final MercadoDto mercadoDTO, final Mercado mercado) {
        mercado.setNombre(mercadoDTO.getNombre());
        mercado.setRut(mercadoDTO.getRut());
        mercado.setDescripcion(mercadoDTO.getDescripcion());
        mercado.setUrlGetTiket(mercadoDTO.getUrlGetTiket());
        return mercado;
    }

    public boolean nombreExists(final String nombre) {
        return mercadoRepository.existsByNombreIgnoreCase(nombre);
    }

    public boolean rutExists(final Long rut) {
        return mercadoRepository.existsByRut(rut);
    }

    public MercadoDto getByRut(final Long rut) {
        return mercadoRepository.findByRut(rut)
                .map(mercado -> mapToDTO(mercado, new MercadoDto()))
                .orElseThrow(NotFoundException::new);
    }

}
