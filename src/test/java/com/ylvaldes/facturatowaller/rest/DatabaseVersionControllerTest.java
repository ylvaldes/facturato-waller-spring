package com.ylvaldes.facturatowaller.rest;

import com.ylvaldes.facturatowaller.service.DatabaseVersionInfo;
import com.ylvaldes.facturatowaller.service.DatabaseVersionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests unitarios para DatabaseVersionController
 * Usa MockMvc standalone para evitar cargar el contexto completo de Spring
 *
 * @author YasmaniLedesmaValdez
 */
@ExtendWith(MockitoExtension.class)
class DatabaseVersionControllerTest {

    private MockMvc mockMvc;

    @Mock
    private DatabaseVersionService databaseVersionService;

    @InjectMocks
    private DatabaseVersionController databaseVersionController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(databaseVersionController).build();
    }

    @Test
    void testGetVersionInfo_Success() throws Exception {
        // Arrange
        DatabaseVersionInfo versionInfo = DatabaseVersionInfo.builder()
                .applicationVersion("1.0.0")
                .databaseVersion("1.0.0")
                .versionsSynchronized(true)
                .autoVersioningEnabled(true)
                .rollbackAllowed(false)
                .build();

        when(databaseVersionService.getVersionInfo()).thenReturn(versionInfo);

        // Act & Assert
        mockMvc.perform(get("/database/version/info")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationVersion").value("1.0.0"))
                .andExpect(jsonPath("$.databaseVersion").value("1.0.0"))
                .andExpect(jsonPath("$.versionsSynchronized").value(true))
                .andExpect(jsonPath("$.autoVersioningEnabled").value(true))
                .andExpect(jsonPath("$.rollbackAllowed").value(false));

        verify(databaseVersionService).getVersionInfo();
    }

    @Test
    void testGetVersionInfo_Error() throws Exception {
        // Arrange
        when(databaseVersionService.getVersionInfo()).thenThrow(new RuntimeException("Database error"));

        // Act & Assert
        mockMvc.perform(get("/database/version/info")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.applicationVersion").value("ERROR"))
                .andExpect(jsonPath("$.databaseVersion").value("ERROR"))
                .andExpect(jsonPath("$.versionsSynchronized").value(false));

        verify(databaseVersionService).getVersionInfo();
    }

    @Test
    void testSynchronizeVersion_Success() throws Exception {
        // Arrange
        doNothing().when(databaseVersionService).synchronizeDatabaseVersion();

        // Act & Assert
        mockMvc.perform(post("/database/version/sync")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sincronización de versión completada exitosamente")));

        verify(databaseVersionService).synchronizeDatabaseVersion();
    }

    @Test
    void testSynchronizeVersion_Error() throws Exception {
        // Arrange
        doThrow(new RuntimeException("Sync error")).when(databaseVersionService).synchronizeDatabaseVersion();

        // Act & Assert
        mockMvc.perform(post("/database/version/sync")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Error durante la sincronización: Sync error")));

        verify(databaseVersionService).synchronizeDatabaseVersion();
    }

    @Test
    void testHealthCheck_Synchronized() throws Exception {
        // Arrange
        DatabaseVersionInfo versionInfo = DatabaseVersionInfo.builder()
                .applicationVersion("1.0.0")
                .databaseVersion("1.0.0")
                .versionsSynchronized(true)
                .build();

        when(databaseVersionService.getVersionInfo()).thenReturn(versionInfo);

        // Act & Assert
        mockMvc.perform(get("/database/version/health")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sistema de versionado funcionando correctamente - Versiones sincronizadas")));

        verify(databaseVersionService).getVersionInfo();
    }

    @Test
    void testHealthCheck_NotSynchronized() throws Exception {
        // Arrange
        DatabaseVersionInfo versionInfo = DatabaseVersionInfo.builder()
                .applicationVersion("1.1.0")
                .databaseVersion("1.0.0")
                .versionsSynchronized(false)
                .build();

        when(databaseVersionService.getVersionInfo()).thenReturn(versionInfo);

        // Act & Assert
        mockMvc.perform(get("/database/version/health")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Versiones no sincronizadas - App: 1.1.0, DB: 1.0.0")));

        verify(databaseVersionService).getVersionInfo();
    }

    @Test
    void testHealthCheck_Error() throws Exception {
        // Arrange
        when(databaseVersionService.getVersionInfo()).thenThrow(new RuntimeException("Health check error"));

        // Act & Assert
        mockMvc.perform(get("/database/version/health")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Error en sistema de versionado: Health check error")));

        verify(databaseVersionService).getVersionInfo();
    }
}
