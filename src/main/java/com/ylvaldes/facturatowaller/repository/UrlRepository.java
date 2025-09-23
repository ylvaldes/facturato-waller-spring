package com.ylvaldes.facturatowaller.repository;

import com.ylvaldes.facturatowaller.domain.Url;
import com.ylvaldes.facturatowaller.dto.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;


public interface UrlRepository extends JpaRepository<Url, Long> {

    boolean existsByUrlIgnoreCase(String url);

    List<Url> findAllByStatus(Status status);

    Optional<Url>  findByUrl(String url);

    List<Url> findAllByStatusAndIdMercado_Nombre(Status status, String mercadoNombre);

    List<Url> findAllByStatusAndIdMercado_Rut(Status status, Long mercadoRut);

    List<Url> findAllByIdMercado_Nombre(String mercadoNombre);

    List<Url> findAllByIdMercado_Rut(Long mercadoRut);

    // Consultas con JOIN FETCH para evitar LazyInitializationException
    @Query("SELECT u FROM Url u JOIN FETCH u.idMercado JOIN FETCH u.idUrlData WHERE u.status = :status")
    List<Url> findAllByStatusWithRelations(Status status);

    @Query("SELECT u FROM Url u JOIN FETCH u.idMercado JOIN FETCH u.idUrlData WHERE u.status = :status AND u.idMercado.nombre = :mercadoNombre")
    List<Url> findAllByStatusAndIdMercado_NombreWithRelations(Status status, String mercadoNombre);

    @Query("SELECT u FROM Url u JOIN FETCH u.idMercado JOIN FETCH u.idUrlData WHERE u.status = :status AND u.idMercado.rut = :mercadoRut")
    List<Url> findAllByStatusAndIdMercado_RutWithRelations(Status status, Long mercadoRut);

    // Método para buscar URL por RUT del mercado, serie y número del comprobante
    @Query("SELECT u FROM Url u JOIN FETCH u.idMercado JOIN FETCH u.idUrlData WHERE u.idMercado.rut = :rut AND u.idUrlData.serie = :serie AND u.idUrlData.numero = :numero")
    Optional<Url> findByRutAndSerieAndNumero(Long rut, String serie, String numero);

}
