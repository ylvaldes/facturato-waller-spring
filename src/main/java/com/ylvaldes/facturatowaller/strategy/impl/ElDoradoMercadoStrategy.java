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
 * Estrategia específica para El Dorado que usa ScanTech
 * RUT: Pendiente de confirmar
 */
@Slf4j
@Component
public class ElDoradoMercadoStrategy extends ScanntechMercadoStrategy {

    @Autowired
    private ScanntechProperties scanntechProperties;
    
    public ElDoradoMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
                                  MercadoProperties mercadoProperties, FileStorageProperties fileStorageProperties,
                                  MercadoRepository mercadoRepository, UrlRepository urlRepository,
                                  RegistroService registroService) {
        super(webClient, objectMapper, mercadoProperties, fileStorageProperties,
              mercadoRepository, urlRepository, registroService);
    }

    @Override
    public String getMercadoName() {
        return "El Dorado";
    }

    @Override
    public boolean canProcess(String rut) {
        String mercado = scanntechProperties.getMercadoByRut(rut);
        return "el-dorado".equals(mercado);
    }

    public boolean canHandle(PdfRequestDto request) {
        return canProcess(request.getRut());
    }

    @Override
    public ProcessingResultDto processPdf(String pdfPath, PdfRequestDto request) {
        log.info("Procesando PDF de El Dorado (ScanTech) para RUT: {}", request.getRut());
        
        // Usar la lógica base de ScanTech pero con nombre específico de El Dorado
        ProcessingResultDto result = super.processPdf(pdfPath, request);
        
        if (result != null) {
            // Personalizar el resultado para El Dorado
            result.setMercado("El Dorado");
            
            // Actualizar productos con información específica de El Dorado
            if (result.getProductos() != null) {
                result.getProductos().forEach(producto -> {
                    producto.setBeneficiario("EL DORADO");
                    producto.setMercado("El Dorado");
                    
                    // Actualizar descripción completa con marca El Dorado
                    if (producto.getDescripcionCompleta() != null) {
                        producto.setDescripcionCompleta(
                            producto.getDescripcionCompleta().replace("EL-DORADO", "EL DORADO")
                        );
                    }
                });
            }
        }
        
        return result;
    }

    /**
     * Categorías específicas de El Dorado
     */
    protected String determineCategory(String descripcion) {
        if (descripcion == null) return "General";
        
        String desc = descripcion.toLowerCase();
        
        // Categorías específicas de El Dorado
        if (desc.contains("aceite") || desc.contains("vinagre") || desc.contains("condimento")) return "Aceites y Condimentos";
        if (desc.contains("agua") || desc.contains("coca") || desc.contains("pepsi") || desc.contains("fanta")) return "Bebidas";
        if (desc.contains("arroz") || desc.contains("fideos") || desc.contains("pasta") || desc.contains("harina")) return "Cereales y Pastas";
        if (desc.contains("azucar") || desc.contains("sal") || desc.contains("pimienta")) return "Condimentos Básicos";
        if (desc.contains("cafe") || desc.contains("té") || desc.contains("mate cocido") || desc.contains("yerba")) return "Infusiones";
        if (desc.contains("leche") || desc.contains("yogur") || desc.contains("queso") || desc.contains("crema")) return "Lácteos";
        if (desc.contains("pan") || desc.contains("galleta") || desc.contains("bizcocho") || desc.contains("medialunas")) return "Panadería";
        if (desc.contains("carne") || desc.contains("pollo") || desc.contains("pescado") || desc.contains("milanesa")) return "Carnicería";
        if (desc.contains("lechuga") || desc.contains("tomate") || desc.contains("papa") || desc.contains("cebolla")) return "Verdulería";
        if (desc.contains("manzana") || desc.contains("banana") || desc.contains("naranja") || desc.contains("pera")) return "Frutería";
        if (desc.contains("detergente") || desc.contains("lavandina") || desc.contains("limpiador") || desc.contains("esponja")) return "Limpieza";
        if (desc.contains("shampoo") || desc.contains("jabón") || desc.contains("pasta dental") || desc.contains("crema")) return "Higiene Personal";
        if (desc.contains("medicamento") || desc.contains("vitamina") || desc.contains("analgesico")) return "Farmacia";
        
        return "General";
    }
}
