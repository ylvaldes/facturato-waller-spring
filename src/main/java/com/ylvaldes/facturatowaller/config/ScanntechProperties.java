package com.ylvaldes.facturatowaller.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

/**
 * Configuración para ScanTech - Sistema usado por múltiples mercados
 */
@Data
@Component
@ConfigurationProperties(prefix = "scanntech")
public class ScanntechProperties {
    
    private String baseUrl;
    private String consultaUrl;
    private Integer timeout;
    private Integer retryAttempts;
    private Integer retryDelay;
    private String method;
    private String contentType;
    
    /**
     * Mapa de mercados que usan ScanTech con sus RUTs correspondientes
     * Formato: mercado -> "rut1,rut2,rut3"
     */
    private Map<String, String> mercados;
    
    /**
     * Determina qué mercado corresponde a un RUT específico
     */
    public String getMercadoByRut(String rut) {
        if (rut == null || rut.trim().isEmpty()) {
            return "unknown";
        }
        
        for (Map.Entry<String, String> entry : mercados.entrySet()) {
            String mercadoName = entry.getKey();
            String ruts = entry.getValue();
            
            if (ruts.contains(rut.trim())) {
                return mercadoName;
            }
        }
        
        return "scanntech-generic";
    }
    
    /**
     * Verifica si un RUT usa ScanTech
     */
    public boolean isScanntech(String rut) {
        if (rut == null || rut.trim().isEmpty()) {
            return false;
        }
        
        for (String ruts : mercados.values()) {
            if (ruts.contains(rut.trim())) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Obtiene el identificador de Ley 19.210 según el RUT (como en la implementación original)
     */
    public String getLey19210Id(String rut) {
        if (rut == null) return "LOLO";
        
        // RUTs que usan "VALE" para Ley 19.210
        if (rut.equals("215913850013") || rut.equals("215528930010") || rut.equals("211229400017") || 
            rut.equals("215058860011") || rut.equals("211412910010") || rut.equals("215131830016") || 
            rut.equals("213938880017") || rut.equals("216270160018") || rut.equals("200013970014") || 
            rut.equals("212125040012")) {
            return "VALE";
        }
        
        // RUT que usa "Ley 1920"
        if (rut.equals("214634020016")) {
            return "Ley 1920";
        }
        
        // Por defecto
        return "LOLO";
    }
    
    /**
     * Construye la URL completa para consultar un CFE en ScanTech
     * Formato: https://efactura.scanntech.com/products.eticket.consultaQR/consultaQR/cfe?rut,tipoCFE,serie,numero,total,fecha,hash
     */
    public String buildConsultaUrl(String rut, String tipoCFE, String serie, String numero, String total, String fecha, String hash) {
        return String.format("%s?%s,%s,%s,%s,%s,%s,%s", 
                consultaUrl, rut, tipoCFE, serie, numero, total, fecha, hash);
    }
}
