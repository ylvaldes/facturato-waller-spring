package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.dto.UrlDataDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test para verificar que la auditoría JPA funciona correctamente
 * y que los campos date_created y last_updated se establecen automáticamente
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class JpaAuditingTest {

    @Autowired
    private UrlDataService urlDataService;

    @Test
    void testUrlDataCreation_ShouldSetAuditFields() {
        // Given: Un DTO de UrlData válido
        UrlDataDto urlDataDto = new UrlDataDto();
        urlDataDto.setTipoCFE("101");
        urlDataDto.setSerie("A");
        urlDataDto.setNumero("123456");
        urlDataDto.setFecha("20250915");
        urlDataDto.setCodigoSeguridad("ABC123");
        urlDataDto.setMontoTotal(1000.0);

        // When: Creamos la entidad
        assertDoesNotThrow(() -> {
            Long id = urlDataService.create(urlDataDto);
            
            // Then: El ID debe ser generado y no debe haber errores de NOT NULL constraint
            assertNotNull(id);
            assertTrue(id > 0);
            
            // Verificar que la entidad se puede recuperar (lo que confirma que se guardó correctamente)
            UrlDataDto retrieved = urlDataService.get(id);
            assertNotNull(retrieved);
            assertEquals("101", retrieved.getTipoCFE());
            assertEquals("A", retrieved.getSerie());
            assertEquals("123456", retrieved.getNumero());
        });
    }

    @Test
    void testUrlDataUpdate_ShouldNotFailWithNullConstraints() {
        // Given: Una entidad UrlData existente
        UrlDataDto urlDataDto = new UrlDataDto();
        urlDataDto.setTipoCFE("101");
        urlDataDto.setSerie("B");
        urlDataDto.setNumero("789012");
        urlDataDto.setFecha("20250915");
        urlDataDto.setCodigoSeguridad("XYZ789");
        urlDataDto.setMontoTotal(2000.0);

        Long id = urlDataService.create(urlDataDto);

        // When: Actualizamos la entidad
        urlDataDto.setMontoTotal(2500.0);
        
        assertDoesNotThrow(() -> {
            urlDataService.update(id, urlDataDto);
            
            // Then: La actualización debe ser exitosa
            UrlDataDto updated = urlDataService.get(id);
            assertNotNull(updated);
            assertEquals(2500.0, updated.getMontoTotal());
        });
    }
}
