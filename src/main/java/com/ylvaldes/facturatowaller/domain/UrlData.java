package com.ylvaldes.facturatowaller.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.SequenceGenerator;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;


@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class UrlData {

    @Id
    @Column(nullable = false, updatable = false)
    @SequenceGenerator(
            name = "URL_DATA_sequence",
            sequenceName = "URL_DATA_sequence",
            allocationSize = 1,
            initialValue = 10000
    )
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "URL_DATA_sequence"
    )
    private Long id;

    @Column(name = "tipo_cfe", nullable = false, length = 3)
    private String tipoCFE;

    @Column(nullable = false, length = 2)
    private String serie;

    @Column(nullable = false, length = 10)
    private String numero;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, length = 6)
    private String codigoSeguridad;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal montoTotal;

    @OneToOne(mappedBy = "urlData", fetch = FetchType.LAZY)
    private Url url;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private OffsetDateTime dateCreated;

    @LastModifiedDate
    @Column(nullable = false)
    private OffsetDateTime lastUpdated;

}
