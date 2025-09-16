package com.ylvaldes.facturatowaller.config;

import com.ylvaldes.facturatowaller.dto.*;
import com.ylvaldes.facturatowaller.service.*;
import com.ylvaldes.facturatowaller.strategy.impl.*;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * Configuración de hints para GraalVM Native compilation
 * 
 * @author YasmaniLedesmaValdez
 */
@Configuration
@ImportRuntimeHints(NativeHintsConfiguration.NativeHints.class)
public class NativeHintsConfiguration {

    static class NativeHints implements RuntimeHintsRegistrar {

        @Override
        public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
            // Register DTOs for reflection
            hints.reflection()
                    .registerType(PdfRequestDto.class, MemberCategory.values())
                    .registerType(ProcessingResultDto.class, MemberCategory.values())
                    .registerType(BatchProcessingResultDto.class, MemberCategory.values())
                    .registerType(PendingDataDto.class, MemberCategory.values());

            // Register services for reflection
            hints.reflection()
                    .registerType(PdfProcessingService.class, MemberCategory.values())
                    .registerType(BatchProcessingService.class, MemberCategory.values());

            // Register strategy implementations for reflection
            registerStrategyClasses(hints);

            // Register Apache PDFBox classes for reflection
            registerPdfBoxClasses(hints);

            // Register Apache POI classes for reflection
            registerPoiClasses(hints);

            // Register WebClient and HTTP classes
            registerWebClientClasses(hints);

            // Register resources
            registerResources(hints);
        }

        private void registerStrategyClasses(RuntimeHints hints) {
            // Register all strategy implementations
            String[] strategyPackages = {
                "com.ylvaldes.facturatowaller.strategy.impl.TataStrategy",
                "com.ylvaldes.facturatowaller.strategy.impl.McdonaldsStrategy",
                "com.ylvaldes.facturatowaller.strategy.impl.DiscoStrategy",
                "com.ylvaldes.facturatowaller.strategy.impl.DevotoStrategy",
                "com.ylvaldes.facturatowaller.strategy.impl.SluckisStrategy",
                "com.ylvaldes.facturatowaller.strategy.impl.ScanntechStrategy"
            };

            for (String className : strategyPackages) {
                try {
                    Class<?> clazz = Class.forName(className);
                    hints.reflection().registerType(clazz, MemberCategory.values());
                } catch (ClassNotFoundException e) {
                    // Strategy class not found, skip
                }
            }
        }

        private void registerPdfBoxClasses(RuntimeHints hints) {
            // Register essential PDFBox classes
            String[] pdfBoxClasses = {
                "org.apache.pdfbox.pdmodel.PDDocument",
                "org.apache.pdfbox.text.PDFTextStripper",
                "org.apache.pdfbox.pdmodel.PDPage",
                "org.apache.pdfbox.pdmodel.PDPageContentStream",
                "org.apache.pdfbox.pdmodel.font.PDFont",
                "org.apache.pdfbox.pdmodel.font.PDType1Font",
                "org.apache.pdfbox.pdmodel.font.Standard14Fonts$FontName"
            };

            for (String className : pdfBoxClasses) {
                try {
                    Class<?> clazz = Class.forName(className);
                    hints.reflection().registerType(clazz, MemberCategory.values());
                } catch (ClassNotFoundException e) {
                    // PDFBox class not found, skip
                }
            }
        }

        private void registerPoiClasses(RuntimeHints hints) {
            // Register essential Apache POI classes
            String[] poiClasses = {
                "org.apache.poi.xssf.usermodel.XSSFWorkbook",
                "org.apache.poi.xssf.usermodel.XSSFSheet",
                "org.apache.poi.xssf.usermodel.XSSFRow",
                "org.apache.poi.xssf.usermodel.XSSFCell",
                "org.apache.poi.ss.usermodel.CellStyle",
                "org.apache.poi.ss.usermodel.Font",
                "org.apache.poi.ss.usermodel.IndexedColors"
            };

            for (String className : poiClasses) {
                try {
                    Class<?> clazz = Class.forName(className);
                    hints.reflection().registerType(clazz, MemberCategory.values());
                } catch (ClassNotFoundException e) {
                    // POI class not found, skip
                }
            }
        }

        private void registerWebClientClasses(RuntimeHints hints) {
            // Register WebClient and HTTP related classes
            String[] webClientClasses = {
                "org.springframework.web.reactive.function.client.WebClient",
                "org.springframework.web.reactive.function.client.WebClient$Builder",
                "org.springframework.http.HttpHeaders",
                "org.springframework.http.MediaType",
                "org.springframework.util.MultiValueMap"
            };

            for (String className : webClientClasses) {
                try {
                    Class<?> clazz = Class.forName(className);
                    hints.reflection().registerType(clazz, MemberCategory.values());
                } catch (ClassNotFoundException e) {
                    // WebClient class not found, skip
                }
            }
        }

        private void registerResources(RuntimeHints hints) {
            // Register application resources
            hints.resources()
                    .registerPattern("application*.yml")
                    .registerPattern("application*.yaml")
                    .registerPattern("application*.properties")
                    .registerPattern("META-INF/spring.factories")
                    .registerPattern("META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports")
                    .registerPattern("org/springframework/boot/logging/logback/defaults.xml")
                    .registerPattern("org/springframework/boot/logging/logback/console-appender.xml")
                    .registerPattern("org/springframework/boot/logging/logback/file-appender.xml");
        }
    }
}
