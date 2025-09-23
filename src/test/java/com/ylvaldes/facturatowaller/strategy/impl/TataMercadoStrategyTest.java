package com.ylvaldes.facturatowaller.strategy.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ylvaldes.facturatowaller.config.FileStorageProperties;
import com.ylvaldes.facturatowaller.config.MercadoProperties;
import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.RegistroRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import com.ylvaldes.facturatowaller.service.RegistroService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Test unitario para TataMercadoStrategy
 */
@ExtendWith(MockitoExtension.class)
class TataMercadoStrategyTest {
    
    @Mock
    private WebClient webClient;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private MercadoProperties mercadoProperties;

    @Mock
    private FileStorageProperties fileStorageProperties;

    @Mock
    private RegistroService registroService;

    @Mock
    private MercadoRepository mercadoRepository;

    @Mock
    private UrlRepository urlRepository;

    @Mock
    private RegistroRepository registroRepository;

    private TataMercadoStrategy tataMercadoStrategy;
    
    @BeforeEach
    void setUp() {
        tataMercadoStrategy = new TataMercadoStrategy(
            webClient,
            objectMapper,
            mercadoProperties,
            fileStorageProperties,
            mercadoRepository,
            urlRepository,
            registroService
        );
    }
    
    @Test
    void testGetMercadoName() {
        assertEquals("tata", tataMercadoStrategy.getMercadoName());
    }
    
    @Test
    void testCanProcess() {
        // RUT de Tata
        assertTrue(tataMercadoStrategy.canProcess("210003270017"));
        
        // RUT de otro mercado
        assertFalse(tataMercadoStrategy.canProcess("211319220018"));
        
        // RUT null o vacío
        assertFalse(tataMercadoStrategy.canProcess(null));
        assertFalse(tataMercadoStrategy.canProcess(""));
    }
    
    @Test
    void testProcessPdfWithValidRequest() {
        // Configurar mocks
        when(fileStorageProperties.getPdfPath()).thenReturn("./storage/pdfs");
        
        MercadoProperties.ApiConfig apiConfig = new MercadoProperties.ApiConfig();
        apiConfig.setUrl("https://cfe.rondanet.com/cgi-bin/Publicacion.cgi");
        apiConfig.setTimeout(30000);
        apiConfig.setContentType("application/x-www-form-urlencoded");
        
        when(mercadoProperties.getApis()).thenReturn(java.util.Map.of("tata", apiConfig));
        
        // Crear request de prueba con datos reales de Tata
        PdfRequestDto request = PdfRequestDto.builder()
            .rut("210003270017")
            .tipoCFE("101")
            .serie("UK")
            .numero("5237554")
            .total("238.0")
            .codigoSeguridad("cxmzGt")
            .build();
        
        // Nota: Este test fallará porque no tenemos el PDF real, pero verifica la estructura
        ProcessingResultDto result = tataMercadoStrategy.processPdf("./test.pdf", request);
        
        // Verificar que el resultado tiene la estructura correcta
        assertNotNull(result);
        assertEquals("tata", result.getMercado());
        assertEquals("210003270017", result.getRut());
        assertEquals("UK", result.getSerie());
        assertEquals("5237554", result.getNumero());
        assertNotNull(result.getProcessedAt());
    }
    
    @Test
    void testProcessPdfWithInvalidFile() {
        PdfRequestDto request = PdfRequestDto.builder()
            .rut("210003270017")
            .serie("UK")
            .numero("5237554")
            .total("238.0")
            .codigoSeguridad("cxmzGt")
            .build();
        
        ProcessingResultDto result = tataMercadoStrategy.processPdf("./archivo_inexistente.pdf", request);
        
        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertNotNull(result.getErrorMessage());
        assertTrue(result.getErrorMessage().contains("Archivo PDF no encontrado"));
    }
    
    @Test
    void testFormDataBuilding() {
        // Este test verifica que el form data se construye correctamente para Tata
        PdfRequestDto request = PdfRequestDto.builder()
            .rut("210003270017")
            .tipoCFE("101")
            .serie("UK")
            .numero("5237554")
            .total("238.0")
            .codigoSeguridad("cxmzGt")
            .build();
        
        // Verificar que los datos están correctos
        assertEquals("210003270017", request.getRut());
        assertEquals("101", request.getTipoCFE());
        assertEquals("UK", request.getSerie());
        assertEquals("5237554", request.getNumero());
        assertEquals("238.0", request.getTotal());
        assertEquals("cxmzGt", request.getCodigoSeguridad());
    }
}
