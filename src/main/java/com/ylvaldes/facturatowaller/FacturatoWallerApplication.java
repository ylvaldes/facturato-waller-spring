package com.ylvaldes.facturatowaller;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Aplicación principal de FacturatoWaller con Spring Boot
 * 
 * @author YasmaniLedesmaValdez
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
@ComponentScan(basePackages = {
        "com.ylvaldes.facturatowaller",
        "org.telegram.telegrambots"
})
public class FacturatoWallerApplication {

    public static void main(String[] args) {
        SpringApplication.run(FacturatoWallerApplication.class, args);
    }
}
