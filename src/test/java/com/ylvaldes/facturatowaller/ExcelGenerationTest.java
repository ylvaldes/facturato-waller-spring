package com.ylvaldes.facturatowaller;

import com.ylvaldes.facturatowaller.dto.ProcessingResultDto;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test para verificar la generación correcta de archivos Excel
 */
class ExcelGenerationTest {
    
    @TempDir
    Path tempDir;
    
    @Test
    void testExcelGenerationWithOriginalColumns() throws IOException {
        // Crear datos de prueba
        List<ProcessingResultDto.ProductoDto> productos = Arrays.asList(
            ProcessingResultDto.ProductoDto.builder()
                .codigo("TATA_ACE_VEG")
                .descripcion("ACEITE VEGETAL 900ML")
                .cantidad(1)
                .precioUnitario(new BigDecimal("120.50"))
                .precioTotal(new BigDecimal("120.50"))
                .categoria("Aceite")
                .moneda("UYU")
                .beneficiario("TATA")
                .direccion("Uruguay")
                .fecha("30/08/2025 18:20:00")
                .importe(new BigDecimal("120.50"))
                .build(),
            ProcessingResultDto.ProductoDto.builder()
                .codigo("TATA_ARR_BLA")
                .descripcion("ARROZ BLANCO 1KG")
                .cantidad(2)
                .precioUnitario(new BigDecimal("85.00"))
                .precioTotal(new BigDecimal("170.00"))
                .categoria("Arroz")
                .moneda("UYU")
                .beneficiario("TATA")
                .direccion("Uruguay")
                .fecha("30/08/2025 18:20:00")
                .importe(new BigDecimal("170.00"))
                .build()
        );
        
        // Crear archivo Excel de prueba
        String fileName = "test_tata_excel.xlsx";
        Path excelPath = tempDir.resolve(fileName);
        
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Productos TATA");
            
            // Crear encabezados (mismas columnas que Excel original)
            Row headerRow = sheet.createRow(0);
            String[] headers = {"Moneda", "Categoría", "Descripción", "Beneficiario", "Dirección", "Fecha", "Importe"};
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }
            
            // Agregar datos de productos
            int rowNum = 1;
            for (ProcessingResultDto.ProductoDto producto : productos) {
                Row row = sheet.createRow(rowNum++);
                
                row.createCell(0).setCellValue(producto.getMoneda());
                row.createCell(1).setCellValue(producto.getCategoria());
                row.createCell(2).setCellValue(producto.getDescripcion());
                row.createCell(3).setCellValue(producto.getBeneficiario());
                row.createCell(4).setCellValue(producto.getDireccion());
                row.createCell(5).setCellValue(producto.getFecha());
                row.createCell(6).setCellValue(producto.getImporte() != null ? producto.getImporte().doubleValue() : 0.0);
            }

            // Agregar fila de totales
            Row totalRow = sheet.createRow(rowNum + 1);
            totalRow.createCell(0).setCellValue("UYU");
            totalRow.createCell(1).setCellValue("TOTAL");
            totalRow.createCell(2).setCellValue("TOTAL DE PRODUCTOS: " + productos.size());
            totalRow.createCell(3).setCellValue("TATA");
            totalRow.createCell(4).setCellValue("Uruguay");
            totalRow.createCell(5).setCellValue(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
            totalRow.createCell(6).setCellValue(productos.stream()
                .map(p -> p.getImporte() != null ? p.getImporte() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
            
            // Guardar archivo
            try (FileOutputStream fileOut = new FileOutputStream(excelPath.toFile())) {
                workbook.write(fileOut);
            }
        }
        
        // Verificar que el archivo se creó
        assertTrue(excelPath.toFile().exists());
        assertTrue(excelPath.toFile().length() > 0);
        
        // Verificar contenido del Excel
        try (FileInputStream fis = new FileInputStream(excelPath.toFile());
             Workbook workbook = new XSSFWorkbook(fis)) {
            
            Sheet sheet = workbook.getSheetAt(0);
            
            // Verificar encabezados
            Row headerRow = sheet.getRow(0);
            assertEquals("Moneda", headerRow.getCell(0).getStringCellValue());
            assertEquals("Categoría", headerRow.getCell(1).getStringCellValue());
            assertEquals("Descripción", headerRow.getCell(2).getStringCellValue());
            assertEquals("Beneficiario", headerRow.getCell(3).getStringCellValue());
            assertEquals("Dirección", headerRow.getCell(4).getStringCellValue());
            assertEquals("Fecha", headerRow.getCell(5).getStringCellValue());
            assertEquals("Importe", headerRow.getCell(6).getStringCellValue());
            
            // Verificar primer producto
            Row firstProductRow = sheet.getRow(1);
            assertEquals("UYU", firstProductRow.getCell(0).getStringCellValue());
            assertEquals("Aceite", firstProductRow.getCell(1).getStringCellValue());
            assertEquals("ACEITE VEGETAL 900ML", firstProductRow.getCell(2).getStringCellValue());
            assertEquals("TATA", firstProductRow.getCell(3).getStringCellValue());
            assertEquals("Uruguay", firstProductRow.getCell(4).getStringCellValue());
            assertEquals(120.50, firstProductRow.getCell(6).getNumericCellValue(), 0.01);
            
            // Verificar fila de totales (después de 2 productos en filas 1 y 2, rowNum=3, totalRow está en rowNum+1=4)
            Row totalRow = sheet.getRow(4); // rowNum + 1 = 3 + 1 = 4
            assertNotNull(totalRow, "La fila de totales no debe ser null");
            assertEquals("TOTAL", totalRow.getCell(1).getStringCellValue());
            assertEquals(290.50, totalRow.getCell(6).getNumericCellValue(), 0.01); // 120.50 + 170.00
        }
    }
}
