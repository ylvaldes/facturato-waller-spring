package com.ylvaldes.facturatowaller.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuración de propiedades para almacenamiento de archivos
 */
@Data
@Component
@ConfigurationProperties(prefix = "file.storage")
public class FileStorageProperties {
    
    private String basePath = "./storage";
    private String pdfPath = "./storage/pdfs";
    private String excelPath = "./storage/excel";
    private String tempPath = "./storage/temp";
}
