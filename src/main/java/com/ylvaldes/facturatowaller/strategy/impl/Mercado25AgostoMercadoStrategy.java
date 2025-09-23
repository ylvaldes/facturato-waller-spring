package com.ylvaldes.facturatowaller.strategy.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ylvaldes.facturatowaller.config.FileStorageProperties;
import com.ylvaldes.facturatowaller.config.MercadoProperties;
import com.ylvaldes.facturatowaller.config.ScanntechProperties;
import com.ylvaldes.facturatowaller.dto.PdfRequestDto;
import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import com.ylvaldes.facturatowaller.repository.MercadoRepository;
import com.ylvaldes.facturatowaller.repository.UrlRepository;
import com.ylvaldes.facturatowaller.service.RegistroService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Estrategia específica para Mercado 25 de Agosto que usa ScanTech
 * RUT: Pendiente de confirmar
 */
@Slf4j
@Component
public class Mercado25AgostoMercadoStrategy extends ScanntechMercadoStrategy {

    @Autowired
    private ScanntechProperties scanntechProperties;
    
    public Mercado25AgostoMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
                                         MercadoProperties mercadoProperties, FileStorageProperties fileStorageProperties,
                                         MercadoRepository mercadoRepository, UrlRepository urlRepository,
                                         RegistroService registroService) {
        super(webClient, objectMapper, mercadoProperties, fileStorageProperties,
              mercadoRepository, urlRepository, registroService);
    }

    @Override
    public String getMercadoName() {
        return "Mercado 25 de Agosto";
    }

    @Override
    public boolean canProcess(String rut) {
        String mercado = scanntechProperties.getMercadoByRut(rut);
        return "mercado-25-agosto".equals(mercado);
    }

    public boolean canHandle(PdfRequestDto request) {
        return canProcess(request.getRut());
    }

    @Override
    public ProcessingResultDto processPdf(String pdfPath, PdfRequestDto request) {
        log.info("Procesando PDF de Mercado 25 de Agosto (ScanTech) para RUT: {}", request.getRut());
        
        // Usar la lógica base de ScanTech pero con nombre específico de Mercado 25 de Agosto
        ProcessingResultDto result = super.processPdf(pdfPath, request);
        
        if (result != null) {
            // Personalizar el resultado para Mercado 25 de Agosto
            result.setMercado("Mercado 25 de Agosto");
            
            // Actualizar productos con información específica de Mercado 25 de Agosto
            if (result.getProductos() != null) {
                result.getProductos().forEach(producto -> {
                    producto.setBeneficiario("MERCADO 25 DE AGOSTO");
                    producto.setMercado("Mercado 25 de Agosto");
                    
                    // Actualizar descripción completa con marca Mercado 25 de Agosto
                    if (producto.getDescripcionCompleta() != null) {
                        producto.setDescripcionCompleta(
                            producto.getDescripcionCompleta().replace("25-AGOSTO", "25 DE AGOSTO")
                        );
                    }
                });
            }
        }
        
        return result;
    }

    /**
     * Categorías específicas de Mercado 25 de Agosto (mercado de barrio tradicional)
     */
    protected String determineCategory(String descripcion) {
        if (descripcion == null) return "General";
        
        String desc = descripcion.toLowerCase();
        
        // Categorías específicas de Mercado 25 de Agosto (mercado de barrio)
        if (desc.contains("aceite") || desc.contains("vinagre") || desc.contains("mayonesa")) return "Aceites y Aderezos";
        if (desc.contains("agua") || desc.contains("gaseosa") || desc.contains("cerveza") || desc.contains("vino")) return "Bebidas";
        if (desc.contains("arroz") || desc.contains("fideos") || desc.contains("polenta") || desc.contains("avena")) return "Cereales";
        if (desc.contains("azucar") || desc.contains("sal") || desc.contains("oregano") || desc.contains("comino")) return "Condimentos";
        if (desc.contains("cafe") || desc.contains("té") || desc.contains("mate") || desc.contains("yerba")) return "Infusiones";
        if (desc.contains("leche") || desc.contains("yogur") || desc.contains("queso") || desc.contains("dulce de leche")) return "Lácteos";
        if (desc.contains("pan") || desc.contains("galleta") || desc.contains("facturas") || desc.contains("torta")) return "Panadería y Confitería";
        if (desc.contains("carne") || desc.contains("pollo") || desc.contains("chorizo") || desc.contains("asado")) return "Carnicería";
        if (desc.contains("papa") || desc.contains("cebolla") || desc.contains("zanahoria") || desc.contains("apio")) return "Verdulería";
        if (desc.contains("manzana") || desc.contains("banana") || desc.contains("durazno") || desc.contains("uva")) return "Frutería";
        if (desc.contains("detergente") || desc.contains("jabón en polvo") || desc.contains("suavizante")) return "Limpieza";
        if (desc.contains("shampoo") || desc.contains("jabón") || desc.contains("pasta dental") || desc.contains("papel higiénico")) return "Higiene";
        if (desc.contains("cigarrillo") || desc.contains("encendedor") || desc.contains("fósforo")) return "Cigarrería";
        if (desc.contains("caramelo") || desc.contains("chocolate") || desc.contains("chicle")) return "Golosinas";
        
        return "Almacén";
    }
}
