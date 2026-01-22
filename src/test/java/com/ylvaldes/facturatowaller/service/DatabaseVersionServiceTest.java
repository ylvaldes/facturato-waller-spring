package com.ylvaldes.facturatowaller.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.info.BuildProperties;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios para DatabaseVersionService
 * 
 * @author YasmaniLedesmaValdez
 */
@ExtendWith(MockitoExtension.class)
class DatabaseVersionServiceTest {

    @Mock
    private DataSource dataSource;

    @Mock
    private BuildProperties buildProperties;

    @Mock
    private Connection connection;

    @Mock
    private PreparedStatement preparedStatement;

    @Mock
    private ResultSet resultSet;

    private DatabaseVersionService databaseVersionService;

    @BeforeEach
    void setUp() {
        databaseVersionService = new DatabaseVersionService(dataSource, Optional.of(buildProperties));
        
        // Configurar propiedades por defecto
        ReflectionTestUtils.setField(databaseVersionService, "autoVersioningEnabled", true);
        ReflectionTestUtils.setField(databaseVersionService, "allowRollback", false);
        ReflectionTestUtils.setField(databaseVersionService, "changeLogPath", "classpath:db/changelog/db-changelog-master.xml");
    }

    @Test
    void testGetVersionInfo_WhenVersionsMatch() throws SQLException {
        // Arrange
        when(buildProperties.getVersion()).thenReturn("1.0.0");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true);
        when(resultSet.getString("version")).thenReturn("1.0.0");

        // Act
        DatabaseVersionInfo result = databaseVersionService.getVersionInfo();

        // Assert
        assertNotNull(result);
        assertEquals("1.0.0", result.getApplicationVersion());
        assertEquals("1.0.0", result.getDatabaseVersion());
        assertTrue(result.isVersionsSynchronized());
        assertTrue(result.isAutoVersioningEnabled());
        assertFalse(result.isRollbackAllowed());
    }

    @Test
    void testGetVersionInfo_WhenVersionsDontMatch() throws SQLException {
        // Arrange
        when(buildProperties.getVersion()).thenReturn("1.1.0");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true);
        when(resultSet.getString("version")).thenReturn("1.0.0");

        // Act
        DatabaseVersionInfo result = databaseVersionService.getVersionInfo();

        // Assert
        assertNotNull(result);
        assertEquals("1.1.0", result.getApplicationVersion());
        assertEquals("1.0.0", result.getDatabaseVersion());
        assertFalse(result.isVersionsSynchronized());
    }

    @Test
    void testGetVersionInfo_WhenNoDatabaseVersion() throws SQLException {
        // Arrange
        when(buildProperties.getVersion()).thenReturn("1.0.0");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false); // No hay versión en BD

        // Act
        DatabaseVersionInfo result = databaseVersionService.getVersionInfo();

        // Assert
        assertNotNull(result);
        assertEquals("1.0.0", result.getApplicationVersion());
        assertNull(result.getDatabaseVersion());
        assertFalse(result.isVersionsSynchronized());
    }

    @Test
    void testGetVersionInfo_WhenNoBuildProperties() throws SQLException {
        // Arrange
        databaseVersionService = new DatabaseVersionService(dataSource, Optional.empty());
        ReflectionTestUtils.setField(databaseVersionService, "autoVersioningEnabled", true);
        ReflectionTestUtils.setField(databaseVersionService, "allowRollback", false);
        
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        // Act
        DatabaseVersionInfo result = databaseVersionService.getVersionInfo();

        // Assert
        assertNotNull(result);
        assertEquals("1.0.0-SNAPSHOT", result.getApplicationVersion()); // Valor por defecto
        assertNull(result.getDatabaseVersion());
        assertFalse(result.isVersionsSynchronized());
    }

    @Test
    void testGetVersionInfo_WhenDatabaseError() throws SQLException {
        // Arrange
        when(buildProperties.getVersion()).thenReturn("1.0.0");
        when(dataSource.getConnection()).thenThrow(new SQLException("Database connection error"));

        // Act
        DatabaseVersionInfo result = databaseVersionService.getVersionInfo();

        // Assert
        // Cuando hay error de conexión, getCurrentDatabaseVersion() retorna null (no lanza excepción)
        // Por lo tanto, getVersionInfo() retorna null como databaseVersion, no "ERROR"
        // "ERROR" solo se retorna cuando hay una excepción en getVersionInfo() mismo
        assertNotNull(result);
        assertEquals("1.0.0", result.getApplicationVersion());
        assertNull(result.getDatabaseVersion()); // El servicio retorna null, no "ERROR"
        assertFalse(result.isVersionsSynchronized());
    }

    @Test
    void testSynchronizeDatabaseVersion_WhenDisabled() {
        // Arrange
        ReflectionTestUtils.setField(databaseVersionService, "autoVersioningEnabled", false);

        // Act & Assert
        assertDoesNotThrow(() -> databaseVersionService.synchronizeDatabaseVersion());
        
        // Verificar que no se intenta conectar a la base de datos
        verifyNoInteractions(dataSource);
    }
}
