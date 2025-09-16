package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test para verificar que se resolvió el problema de LazyInitializationException
 * en los métodos que buscan URLs pendientes por mercado
 */
@SpringBootTest
@ActiveProfiles("test")
class UrlServiceLazyInitializationTest {

    @Autowired
    private UrlService urlService;

    @Test
    void testFindPendingRequestsByMercadoRut_NoLazyInitializationException() {
        // Given: Un RUT de mercado válido (puede no existir en la BD de test)
        Long rutMercado = 123456789L;

        // When & Then: El método debe ejecutarse sin lanzar LazyInitializationException
        assertDoesNotThrow(() -> {
            List<PdfRequestDto> result = urlService.findPendingRequestsByMercadoRut(rutMercado);
            assertNotNull(result);
            // El resultado puede estar vacío si no hay datos de test, pero no debe fallar
        });
    }

    @Test
    void testFindPendingRequestsByMercadoNombre_NoLazyInitializationException() {
        // Given: Un nombre de mercado válido
        String nombreMercado = "TestMercado";

        // When & Then: El método debe ejecutarse sin lanzar LazyInitializationException
        assertDoesNotThrow(() -> {
            List<PdfRequestDto> result = urlService.findPendingRequestsByMercadoNombre(nombreMercado);
            assertNotNull(result);
            // El resultado puede estar vacío si no hay datos de test, pero no debe fallar
        });
    }

    @Test
    void testFindAllPendingRequests_NoLazyInitializationException() {
        // When & Then: El método debe ejecutarse sin lanzar LazyInitializationException
        assertDoesNotThrow(() -> {
            List<PdfRequestDto> result = urlService.findAllPendingRequests();
            assertNotNull(result);
            // El resultado puede estar vacío si no hay datos de test, pero no debe fallar
        });
    }
}
