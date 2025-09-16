package com.ylvaldes.facturatowaller.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Configuración de propiedades para los mercados
 */
@Data
@Component
@ConfigurationProperties(prefix = "mercados")
public class MercadoProperties {
    
    private Map<String, ApiConfig> apis;
    
    @Data
    public static class ApiConfig {
        private String url;
        private Integer timeout = 30000;
        private Integer retryAttempts = 3;
        private Integer retryDelay = 2000;
        private String method = "POST"; // POST o GET
        private String contentType = "application/json"; // Content-Type por defecto
        private Map<String, String> headers;
        private Map<String, String> parameters;
    }
    
    /**
     * Obtiene la configuración de un mercado específico
     */
    public ApiConfig getApiConfig(String mercado) {
        return apis != null ? apis.get(mercado.toLowerCase()) : null;
    }
}
