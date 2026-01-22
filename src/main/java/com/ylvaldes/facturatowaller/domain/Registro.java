package com.ylvaldes.facturatowaller.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;


@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class Registro {

    @Id
    @Column(nullable = false, updatable = false)
    @SequenceGenerator(
            name = "registro_sequence",
            sequenceName = "registro_sequence",
            allocationSize = 1,
            initialValue = 10000
    )
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "registro_sequence"
    )
    private Long id;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal importe;

    @Column(nullable = false)
    private String moneda;

    @Column(nullable = false)
    private String categoria;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false)
    private String descripcion;

    @Column(nullable = false)
    private String beneficiario;

    @Column(nullable = false)
    private String direccion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_url_id")
    private Url idUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_mercado_id")
    private Mercado idMercado;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private OffsetDateTime dateCreated;

    @LastModifiedDate
    @Column(nullable = false)
    private OffsetDateTime lastUpdated;

    // Campos adicionales agregados en v1.1.0
    @Column(name = "codigo_producto", length = 100)
    private String codigoProducto;

    @Column(name = "descripcion_completa", columnDefinition = "TEXT")
    private String descripcionCompleta;

    @Column(name = "cantidad")
    private Integer cantidad;

    @Column(name = "precio_unitario", precision = 19, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "precio_total", precision = 19, scale = 2)
    private BigDecimal precioTotal;

    @Column(name = "unidad_medida", length = 20)
    private String unidadMedida;

    @Column(name = "archivo_excel_generado")
    private String archivoExcelGenerado;

    @Column(name = "fecha_procesamiento")
    private LocalDateTime fechaProcesamiento;

}
