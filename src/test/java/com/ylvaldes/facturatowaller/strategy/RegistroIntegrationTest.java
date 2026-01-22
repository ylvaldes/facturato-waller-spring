package com.ylvaldes.facturatowaller.strategy;

import com.ylvaldes.facturatowaller.domain.Mercado;
import com.ylvaldes.facturatowaller.domain.Registro;
import com.ylvaldes.facturatowaller.domain.Url;
import com.ylvaldes.facturatowaller.domain.UrlData;
import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.dto.RegistroDto;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.RegistroRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import com.ylvaldes.facturatowaller.service.RegistroService;
import com.ylvaldes.facturatowaller.strategy.impl.TataMercadoStrategy;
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
 * Test de integración para verificar que los productos se guardan correctamente en la BD
 */
@ExtendWith(MockitoExtension.class)
class RegistroIntegrationTest {

    @Mock
    private RegistroService registroService;
    
    @Mock
    private MercadoRepository mercadoRepository;
    
    @Mock
    private UrlRepository urlRepository;
    
    @Mock
    private RegistroRepository registroRepository;

    private TestableAbstractMercadoStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new TestableAbstractMercadoStrategy(
            registroService, mercadoRepository, urlRepository, registroRepository
        );
    }

    @Test
    void testConvertProductosToRegistros_WithValidData() {
        // Preparar datos de prueba
        List<ProcessingResultDto.ProductoDto> productos = Arrays.asList(
            ProcessingResultDto.ProductoDto.builder()
                .codigo("TATA_001")
                .descripcion("Aceite Vegetal")
                .descripcionCompleta("Aceite Vegetal 900ml Premium")
                .cantidad(2)
                .precioUnitario(new BigDecimal("120.50"))
                .precioTotal(new BigDecimal("241.00"))
                .unidadMedida("U")
                .categoria("Aceites")
                .moneda("UYU")
                .beneficiario("TATA")
                .direccion("Uruguay")
                .fecha("22/09/2025 14:30:00")
                .importe(new BigDecimal("241.00"))
                .build(),
            ProcessingResultDto.ProductoDto.builder()
                .codigo("TATA_002")
                .descripcion("Arroz Blanco")
                .descripcionCompleta("Arroz Blanco Grano Largo 1Kg")
                .cantidad(1)
                .precioUnitario(new BigDecimal("85.00"))
                .precioTotal(new BigDecimal("85.00"))
                .unidadMedida("Kg")
                .categoria("Cereales")
                .moneda("UYU")
                .beneficiario("TATA")
                .direccion("Uruguay")
                .fecha("22/09/2025 14:30:00")
                .importe(new BigDecimal("85.00"))
                .build()
        );

        PdfRequestDto request = PdfRequestDto.builder()
            .rut("210003270017")
            .serie("A")
            .numero("001")
            .total(new BigDecimal("326.00"))
            .codigoSeguridad("abc123")
            .build();

        // Configurar mocks - usar "testa" que es el nombre retornado por getMercadoName()
        Mercado mercado = new Mercado();
        mercado.setId(1L);
        mercado.setNombre("testa");
        mercado.setRut(210003270017L);
        when(mercadoRepository.findByNombreIgnoreCase("testa")).thenReturn(Optional.of(mercado));

        Url url = new Url();
        url.setId(100L);
        url.setUrl("https://example.com/pdf");
        when(urlRepository.findByRutAndSerieAndNumero(210003270017L, "A", "001"))
            .thenReturn(Optional.of(url));

        when(registroService.createBatch(anyList())).thenReturn(Arrays.asList(1L, 2L));

        // Ejecutar
        strategy.convertProductosToRegistros(productos, request);

        // Verificar que se llamó al servicio con los datos correctos
        verify(registroService, times(1)).createBatch(argThat(registroDtos -> {
            List<RegistroDto> dtos = (List<RegistroDto>) registroDtos;

            // Verificar que se crearon 2 registros
            assertEquals(2, dtos.size());

            // Verificar primer registro
            RegistroDto dto1 = dtos.get(0);
            assertEquals("TATA_001", dto1.getCodigoProducto());
            assertEquals("Aceite Vegetal 900ml Premium", dto1.getDescripcionCompleta());
            assertEquals(Integer.valueOf(2), dto1.getCantidad());
            assertEquals(0, new BigDecimal("120.50").compareTo(dto1.getPrecioUnitario()));
            assertEquals(0, new BigDecimal("241.00").compareTo(dto1.getPrecioTotal()));
            assertEquals("U", dto1.getUnidadMedida());
            assertEquals(Long.valueOf(100), dto1.getIdUrl());
            assertEquals(Long.valueOf(1), dto1.getIdMercado());
            assertNotNull(dto1.getArchivoExcelGenerado());
            assertNotNull(dto1.getFechaProcesamiento());

            // Verificar segundo registro
            RegistroDto dto2 = dtos.get(1);
            assertEquals("TATA_002", dto2.getCodigoProducto());
            assertEquals("Arroz Blanco Grano Largo 1Kg", dto2.getDescripcionCompleta());
            assertEquals(Integer.valueOf(1), dto2.getCantidad());
            assertEquals(0, new BigDecimal("85.00").compareTo(dto2.getPrecioUnitario()));
            assertEquals(0, new BigDecimal("85.00").compareTo(dto2.getPrecioTotal()));
            assertEquals("Kg", dto2.getUnidadMedida());
            
            return true;
        }));
    }

    @Test
    void testConvertProductosToRegistros_WithoutUrl() {
        // Test cuando no se encuentra la URL
        List<ProcessingResultDto.ProductoDto> productos = Arrays.asList(
            ProcessingResultDto.ProductoDto.builder()
                .codigo("TATA_001")
                .descripcion("Producto Test")
                .cantidad(1)
                .precioUnitario(new BigDecimal("100.00"))
                .precioTotal(new BigDecimal("100.00"))
                .build()
        );

        PdfRequestDto request = PdfRequestDto.builder()
            .rut("999999999")
            .serie("X")
            .numero("999")
            .build();

        // Configurar mocks - usar "testa" que es el nombre retornado por getMercadoName()
        Mercado mercado = new Mercado();
        mercado.setId(1L);
        mercado.setNombre("testa");
        when(mercadoRepository.findByNombreIgnoreCase("testa")).thenReturn(Optional.of(mercado));

        // URL no encontrada
        when(urlRepository.findByRutAndSerieAndNumero(999999999L, "X", "999"))
            .thenReturn(Optional.empty());

        when(registroService.createBatch(anyList())).thenReturn(Arrays.asList(1L));

        // Ejecutar
        strategy.convertProductosToRegistros(productos, request);

        // Verificar que se guardó sin ID URL
        verify(registroService, times(1)).createBatch(argThat(registroDtos -> {
            List<RegistroDto> dtos = (List<RegistroDto>) registroDtos;
            RegistroDto dto = dtos.get(0);
            assertNull(dto.getIdUrl()); // URL debe ser null
            assertEquals(Long.valueOf(1), dto.getIdMercado()); // Mercado debe estar presente
            return true;
        }));
    }

    @Test
    void testGenerateExcelFileName() {
        PdfRequestDto request = PdfRequestDto.builder()
            .rut("210003270017")
            .serie("A")
            .numero("001")
            .build();

        String fileName = strategy.generateExcelFileName(request);
        
        assertNotNull(fileName);
        assertTrue(fileName.startsWith("testa_210003270017_A_001_"));
        assertTrue(fileName.endsWith(".xlsx"));
    }

    /**
     * Clase de prueba que extiende AbstractMercadoStrategy para poder testear los métodos protegidos
     */
    private static class TestableAbstractMercadoStrategy extends AbstractMercadoStrategy {
        
        public TestableAbstractMercadoStrategy(RegistroService registroService,
                                             MercadoRepository mercadoRepository,
                                             UrlRepository urlRepository,
                                             RegistroRepository registroRepository) {
            super(null, null, null, null, mercadoRepository, urlRepository, registroService);
        }

        @Override
        public String getMercadoName() {
            return "testa"; // Nombre de prueba
        }

        @Override
        public boolean canProcess(String rut) {
            return true;
        }

        @Override
        public ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request) {
            return ProcessingResultDto.builder()
                .success(true)
                .mercado("testa")
                .rut(request.getRut())
                .serie(request.getSerie())
                .numero(request.getNumero())
                .processedAt(LocalDateTime.now())
                .build();
        }

        // Hacer públicos los métodos protegidos para testing
        @Override
        public void convertProductosToRegistros(List<ProcessingResultDto.ProductoDto> productos, PdfRequestDto request) {
            super.convertProductosToRegistros(productos, request);
        }

        @Override
        public String generateExcelFileName(PdfRequestDto request) {
            return super.generateExcelFileName(request);
        }
    }
}
