package com.ylvaldes.facturatowaller.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador de prueba para verificar que Spring detecta los controladores
 */
@Slf4j
@RestController
@RequestMapping("/test")
public class TestController {
    
    @GetMapping("/hello")
    public ResponseEntity<String> hello() {
        log.info("Test endpoint called");
        return ResponseEntity.ok("Hello from Spring Boot 3.5.5!");
    }
    
    @GetMapping("/batch-test")
    public ResponseEntity<String> batchTest() {
        log.info("Batch test endpoint called");
        return ResponseEntity.ok("Batch processing endpoints are working!");
    }
}
