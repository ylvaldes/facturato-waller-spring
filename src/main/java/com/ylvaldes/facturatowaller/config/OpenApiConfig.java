package com.ylvaldes.facturatowaller.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuración de OpenAPI/Swagger para documentación de la API
 */
@Configuration
public class OpenApiConfig {
    
    @Value("${server.port:8081}")
    private String serverPort;
    
    @Value("${server.servlet.context-path:/api/v1}")
    private String contextPath;
    
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("FacturatoWaller API")
                .description("Sistema de procesamiento de PDFs de mercados uruguayos con Spring Boot 3.5.5")
                .version("2.0.0")
                .contact(new Contact()
                    .name("Yasmani Ledesma Valdez")
                    .email("yasmani@example.com")
                    .url("https://github.com/ylvaldes"))
                .license(new License()
                    .name("MIT License")
                    .url("https://opensource.org/licenses/MIT")))
            .servers(List.of(
                new Server()
                    .url("http://localhost:" + serverPort + contextPath)
                    .description("Servidor de desarrollo"),
                new Server()
                    .url("https://api.facturatowaller.com/api/v1")
                    .description("Servidor de producción")
            ));
    }
}
