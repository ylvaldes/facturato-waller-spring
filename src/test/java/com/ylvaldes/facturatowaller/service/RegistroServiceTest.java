package com.ylvaldes.facturatowaller.service;

import com.ylvaldes.facturatowaller.domain.Mercado;
import com.ylvaldes.facturatowaller.domain.Registro;
import com.ylvaldes.facturatowaller.domain.Url;
import com.ylvaldes.facturatowaller.dto.RegistroDto;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.RegistroRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Test unitario para RegistroService con los nuevos campos v1.1.0
 */
@ExtendWith(MockitoExtension.class)
class RegistroServiceTest {

    @Mock
    private RegistroRepository registroRepository;

    @Mock
    private UrlRepository urlRepository;

    @Mock
    private MercadoRepository mercadoRepository;

    private RegistroService registroService;

    @BeforeEach
    void setUp() {
        registroService = new RegistroService(registroRepository, urlRepository, mercadoRepository);
    }

    @Test
    void testCreateBatch_WithNewFields() {
        // Preparar datos de prueba con los nuevos campos
        List<RegistroDto> registroDtos = Arrays.asList(
            createRegistroDto("PROD_001", "Producto 1", 2, new BigDecimal("50.00"), new BigDecimal("100.00"), "U"),
            createRegistroDto("PROD_002", "Producto 2", 1, new BigDecimal("75.00"), new BigDecimal("75.00"), "Kg")
        );

        // Configurar mocks
        when(registroRepository.save(any(Registro.class))).thenAnswer(invocation -> {
            Registro registro = invocation.getArgument(0);
            registro.setId(1L); // Simular ID generado
            return registro;
        });

        // Ejecutar
        List<Long> result = registroService.createBatch(registroDtos);

        // Verificar
        assertEquals(2, result.size());
        verify(registroRepository, times(2)).save(argThat(registro -> {
            // Verificar que los nuevos campos se mapean correctamente
            assertNotNull(registro.getCodigoProducto());
            assertNotNull(registro.getDescripcionCompleta());
            assertNotNull(registro.getCantidad());
            assertNotNull(registro.getPrecioUnitario());
            assertNotNull(registro.getPrecioTotal());
            assertNotNull(registro.getUnidadMedida());
            assertNotNull(registro.getArchivoExcelGenerado());
            assertNotNull(registro.getFechaProcesamiento());
            return true;
        }));
    }

    @Test
    void testCreate_WithCompleteData() {
        // Preparar DTO con todos los campos
        RegistroDto dto = createRegistroDto("TEST_001", "Producto Test Completo", 3, new BigDecimal("25.50"), new BigDecimal("76.50"), "Lt");
        dto.setIdUrl(100L);
        dto.setIdMercado(1L);

        // Configurar mocks para Url y Mercado
        Url url = new Url();
        url.setId(100L);
        when(urlRepository.findById(100L)).thenReturn(Optional.of(url));

        Mercado mercado = new Mercado();
        mercado.setId(1L);
        when(mercadoRepository.findById(1L)).thenReturn(Optional.of(mercado));

        // Configurar mock para save
        when(registroRepository.save(any(Registro.class))).thenAnswer(invocation -> {
            Registro registro = invocation.getArgument(0);
            registro.setId(1L);
            return registro;
        });

        // Ejecutar
        Long result = registroService.create(dto);

        // Verificar
        assertEquals(1L, result);
        verify(registroRepository, times(1)).save(argThat(registro -> {
            assertEquals("TEST_001", registro.getCodigoProducto());
            // El helper agrega " - Descripción completa" al final
            assertTrue(registro.getDescripcionCompleta().contains("Producto Test Completo"));
            assertEquals(Integer.valueOf(3), registro.getCantidad());
            assertEquals(0, new BigDecimal("25.50").compareTo(registro.getPrecioUnitario()));
            assertEquals(0, new BigDecimal("76.50").compareTo(registro.getPrecioTotal()));
            assertEquals("Lt", registro.getUnidadMedida());
            // Verificar que las relaciones se asignaron correctamente
            assertNotNull(registro.getIdUrl());
            assertEquals(Long.valueOf(100), registro.getIdUrl().getId());
            assertNotNull(registro.getIdMercado());
            assertEquals(Long.valueOf(1), registro.getIdMercado().getId());
            return true;
        }));
    }

    @Test
    void testUpdate_WithNewFields() {
        // Preparar datos
        Long registroId = 1L;
        RegistroDto dto = createRegistroDto("UPD_001", "Producto Actualizado", 5, new BigDecimal("30.00"), new BigDecimal("150.00"), "U");

        Registro existingRegistro = new Registro();
        existingRegistro.setId(registroId);
        existingRegistro.setCodigoProducto("OLD_001");

        // Configurar mocks
        when(registroRepository.findById(registroId)).thenReturn(Optional.of(existingRegistro));
        when(registroRepository.save(any(Registro.class))).thenReturn(existingRegistro);

        // Ejecutar
        registroService.update(registroId, dto);

        // Verificar
        verify(registroRepository, times(1)).save(argThat(registro -> {
            assertEquals("UPD_001", registro.getCodigoProducto());
            // El helper agrega " - Descripción completa" al final
            assertTrue(registro.getDescripcionCompleta().contains("Producto Actualizado"));
            assertEquals(Integer.valueOf(5), registro.getCantidad());
            assertEquals(0, new BigDecimal("30.00").compareTo(registro.getPrecioUnitario()));
            assertEquals(0, new BigDecimal("150.00").compareTo(registro.getPrecioTotal()));
            assertEquals("U", registro.getUnidadMedida());
            return true;
        }));
    }

    @Test
    void testFindById_ReturnsCorrectData() {
        // Preparar datos
        Long registroId = 1L;
        Registro registro = new Registro();
        registro.setId(registroId);
        registro.setCodigoProducto("FIND_001");
        registro.setDescripcionCompleta("Producto Encontrado");
        registro.setCantidad(2);
        registro.setPrecioUnitario(new BigDecimal("45.00"));
        registro.setPrecioTotal(new BigDecimal("90.00"));
        registro.setUnidadMedida("Kg");
        registro.setArchivoExcelGenerado("test_file.xlsx");
        registro.setFechaProcesamiento(LocalDateTime.now());

        // Configurar mock
        when(registroRepository.findById(registroId)).thenReturn(Optional.of(registro));

        // Ejecutar
        RegistroDto result = registroService.get(registroId);

        // Verificar
        assertNotNull(result);
        RegistroDto dto = result;
        assertEquals("FIND_001", dto.getCodigoProducto());
        assertEquals("Producto Encontrado", dto.getDescripcionCompleta());
        assertEquals(Integer.valueOf(2), dto.getCantidad());
        assertEquals(new BigDecimal("45.00"), dto.getPrecioUnitario());
        assertEquals(new BigDecimal("90.00"), dto.getPrecioTotal());
        assertEquals("Kg", dto.getUnidadMedida());
        assertEquals("test_file.xlsx", dto.getArchivoExcelGenerado());
        assertNotNull(dto.getFechaProcesamiento());
    }

    @Test
    void testCreateBatch_EmptyList() {
        // Ejecutar con lista vacía
        List<Long> result = registroService.createBatch(Arrays.asList());

        // Verificar
        assertTrue(result.isEmpty());
        verify(registroRepository, never()).save(any());
    }

    @Test
    void testCreateBatch_NullList() {
        // Ejecutar con lista null - debe manejar null gracefully o lanzar excepción
        // El servicio actual no maneja null, así que esperamos NullPointerException
        assertThrows(NullPointerException.class, () -> registroService.createBatch(null));
    }

    /**
     * Método helper para crear RegistroDto de prueba
     */
    private RegistroDto createRegistroDto(String codigo, String descripcion, Integer cantidad,
                                        BigDecimal precioUnitario, BigDecimal precioTotal, String unidadMedida) {
        RegistroDto dto = new RegistroDto();

        // Campos básicos (compatibilidad Excel original)
        dto.setImporte(precioTotal);
        dto.setMoneda("UYU");
        dto.setCategoria("Test");
        dto.setDescripcion(descripcion);
        dto.setBeneficiario("Test Mercado");
        dto.setDireccion("Uruguay");
        dto.setFecha(LocalDateTime.now());

        // Campos nuevos v1.1.0
        dto.setCodigoProducto(codigo);
        dto.setDescripcionCompleta(descripcion + " - Descripción completa");
        dto.setCantidad(cantidad);
        dto.setPrecioUnitario(precioUnitario);
        dto.setPrecioTotal(precioTotal);
        dto.setUnidadMedida(unidadMedida);
        dto.setArchivoExcelGenerado("test_excel_" + codigo + ".xlsx");
        dto.setFechaProcesamiento(LocalDateTime.now());

        return dto;
    }
}
