package com.ylvaldes.facturatowaller.strategy.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests básicos para las estrategias de ScanTech (nuevos mercados)
 */
class ScanntechMercadoStrategyTest {

    @Test
    void testScanntechImplementationExists() {
        // Test básico para verificar que las clases existen
        assertDoesNotThrow(() -> {
            SuperACostoMercadoStrategy superACosto = new SuperACostoMercadoStrategy(null, null, null, null, null, null, null);
            assertNotNull(superACosto);
            assertEquals("SuperA Costo", superACosto.getMercadoName());
        });

        assertDoesNotThrow(() -> {
            ElDoradoMercadoStrategy elDorado = new ElDoradoMercadoStrategy(null, null, null, null, null, null, null);
            assertNotNull(elDorado);
            assertEquals("El Dorado", elDorado.getMercadoName());
        });

        assertDoesNotThrow(() -> {
            Mercado25AgostoMercadoStrategy mercado25 = new Mercado25AgostoMercadoStrategy(null, null, null, null, null, null, null);
            assertNotNull(mercado25);
            assertEquals("Mercado 25 de Agosto", mercado25.getMercadoName());
        });
    }

    @Test
    void testCategoryDetermination() {
        // Test de categorización básica
        SuperACostoMercadoStrategy strategy = new SuperACostoMercadoStrategy(null, null, null, null, null, null, null);

        assertEquals("Aceites y Condimentos", strategy.determineCategory("aceite de oliva"));
        assertEquals("Bebidas", strategy.determineCategory("agua mineral"));
        assertEquals("Cereales y Harinas", strategy.determineCategory("arroz blanco"));
        assertEquals("Lácteos", strategy.determineCategory("leche entera"));
        assertEquals("Productos Básicos", strategy.determineCategory("producto desconocido"));
    }
}
