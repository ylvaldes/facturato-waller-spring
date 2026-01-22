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
 * Estrategia específica para SuperA Costo que usa ScanTech
 * RUT: 200103660014
 * 
 * Ejemplo de URL: https://efactura.scanntech.com/products.eticket.consultaQR/consultaQR/cfe?200103660014,101,A,570366,1280,27%2F08%2F2025,vrWGrM
 */
@Slf4j
@Component
public class SuperACostoMercadoStrategy extends ScanntechMercadoStrategy {

    @Autowired
    private ScanntechProperties scanntechProperties;
    
    public SuperACostoMercadoStrategy(WebClient webClient, ObjectMapper objectMapper,
                                     MercadoProperties mercadoProperties, FileStorageProperties fileStorageProperties,
                                     MercadoRepository mercadoRepository, UrlRepository urlRepository,
                                     RegistroService registroService) {
        super(webClient, objectMapper, mercadoProperties, fileStorageProperties,
              mercadoRepository, urlRepository, registroService);
    }

    @Override
    public String getMercadoName() {
        return "Super_al_Costo";
    }

    @Override
    public boolean canProcess(String rut) {
        String mercado = scanntechProperties.getMercadoByRut(rut);
        return "supera-costo".equals(mercado);
    }

    public boolean canHandle(PdfRequestDto request) {
        return canProcess(request.getRut());
    }

    @Override
    public ProcessingResultDto processPdf(String pdfPath, PdfRequestDto request) {
        log.info("Procesando PDF de SuperA Costo (ScanTech) para RUT: {}", request.getRut());
        
        // Usar la lógica base de ScanTech pero con nombre específico de SuperA Costo
        ProcessingResultDto result = super.processPdf(pdfPath, request);
        
        if (result != null) {
            // Personalizar el resultado para SuperA Costo
            result.setMercado("Super_al_Costo");
            
            // Actualizar productos con información específica de SuperA Costo
            if (result.getProductos() != null) {
                result.getProductos().forEach(producto -> {
                    producto.setBeneficiario("SUPER AL COSTO");
                    producto.setMercado("Super_al_Costo");
                    
                    // Actualizar descripción completa con marca SuperA Costo
                    if (producto.getDescripcionCompleta() != null) {
                        producto.setDescripcionCompleta(
                            producto.getDescripcionCompleta().replace("SUPER_AL_COSTO", "SUPERA COSTO")
                        );
                    }
                });
            }
        }
        
        return result;
    }

    /**
     * Categorías específicas de SuperA Costo (supermercado de descuento)
     */
    protected String determineCategory(String descripcion) {
        if (descripcion == null) return "General";
        
        String desc = descripcion.toLowerCase();
        
        // Categorías específicas de SuperA Costo (enfocado en productos básicos y económicos)
        if (desc.contains("aceite") || desc.contains("oliva") || desc.contains("girasol")) return "Aceites y Condimentos";
        if (desc.contains("agua") || desc.contains("gaseosa") || desc.contains("jugo") || desc.contains("bebida")) return "Bebidas";
        if (desc.contains("arroz") || desc.contains("fideos") || desc.contains("harina") || desc.contains("polenta")) return "Cereales y Harinas";
        if (desc.contains("azucar") || desc.contains("sal") || desc.contains("condimento")) return "Condimentos Básicos";
        if (desc.contains("cafe") || desc.contains("té") || desc.contains("mate") || desc.contains("yerba")) return "Infusiones";
        if (desc.contains("leche") || desc.contains("yogur") || desc.contains("queso") || desc.contains("manteca")) return "Lácteos";
        if (desc.contains("pan") || desc.contains("galleta") || desc.contains("bizcocho") || desc.contains("tostada")) return "Panificados";
        if (desc.contains("carne") || desc.contains("pollo") || desc.contains("chorizo") || desc.contains("jamón")) return "Carnes y Fiambres";
        if (desc.contains("papa") || desc.contains("cebolla") || desc.contains("tomate") || desc.contains("verdura")) return "Verduras";
        if (desc.contains("manzana") || desc.contains("banana") || desc.contains("naranja") || desc.contains("fruta")) return "Frutas";
        if (desc.contains("detergente") || desc.contains("lavandina") || desc.contains("limpiador")) return "Limpieza";
        if (desc.contains("shampoo") || desc.contains("jabón") || desc.contains("pasta dental") || desc.contains("desodorante")) return "Higiene Personal";
        if (desc.contains("pañal") || desc.contains("toalla") || desc.contains("papel higiénico")) return "Cuidado Personal";
        
        return "Productos Básicos";
    }
}
