package com.ylvaldes.facturatowaller.factory;

import com.ylvaldes.facturatowaller.strategy.MercadoProcessingStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Factory para obtener la estrategia de procesamiento adecuada según el mercado
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MercadoStrategyFactory {
    
    private final List<MercadoProcessingStrategy> strategies;
    private Map<String, MercadoProcessingStrategy> strategyMap;
    
    /**
     * Inicializa el mapa de estrategias después de la inyección de dependencias
     */
    private void initializeStrategyMap() {
        if (strategyMap == null) {
            strategyMap = strategies.stream()
                .collect(Collectors.toMap(
                    strategy -> strategy.getMercadoName().toLowerCase(),
                    Function.identity()
                ));
            
            log.info("Estrategias de mercado inicializadas: {}", strategyMap.keySet());
        }
    }
    
    /**
     * Obtiene la estrategia por nombre de mercado
     */
    public MercadoProcessingStrategy getStrategy(String mercadoName) {
        initializeStrategyMap();
        
        if (mercadoName == null) {
            throw new IllegalArgumentException("El nombre del mercado no puede ser null");
        }
        
        MercadoProcessingStrategy strategy = strategyMap.get(mercadoName.toLowerCase());
        
        if (strategy == null) {
            throw new IllegalArgumentException("No se encontró estrategia para el mercado: " + mercadoName);
        }
        
        return strategy;
    }
    
    /**
     * Obtiene la estrategia por RUT
     */
    public MercadoProcessingStrategy getStrategyByRut(String rut) {
        initializeStrategyMap();

        if (rut == null || rut.trim().isEmpty()) {
            throw new IllegalArgumentException("El RUT no puede ser null o vacío");
        }

        List<MercadoProcessingStrategy> matchingStrategies = strategies.stream()
            .filter(strategy -> strategy.canProcess(rut))
            .toList();

        if (matchingStrategies.isEmpty()) {
            throw new IllegalArgumentException("No se encontró estrategia para el RUT: " + rut);
        }

        // Si hay múltiples estrategias para el mismo RUT (caso Disco/Devoto)
        if (matchingStrategies.size() > 1) {
            log.warn("Múltiples estrategias encontradas para RUT {}: {}. Usando la primera: {}",
                    rut,
                    matchingStrategies.stream().map(MercadoProcessingStrategy::getMercadoName).toList(),
                    matchingStrategies.getFirst().getMercadoName());
        }

        return matchingStrategies.getFirst();
    }

    /**
     * Obtiene la estrategia por RUT con preferencia de mercado
     */
    public MercadoProcessingStrategy getStrategyByRutWithPreference(String rut, String preferredMercado) {
        initializeStrategyMap();

        if (rut == null || rut.trim().isEmpty()) {
            throw new IllegalArgumentException("El RUT no puede ser null o vacío");
        }

        List<MercadoProcessingStrategy> matchingStrategies = strategies.stream()
            .filter(strategy -> strategy.canProcess(rut))
            .toList();

        if (matchingStrategies.isEmpty()) {
            throw new IllegalArgumentException("No se encontró estrategia para el RUT: " + rut);
        }

        // Si se especifica una preferencia, buscarla
        if (preferredMercado != null && !preferredMercado.trim().isEmpty()) {
            return matchingStrategies.stream()
                .filter(strategy -> strategy.getMercadoName().equalsIgnoreCase(preferredMercado.trim()))
                .findFirst()
                .orElse(matchingStrategies.getFirst());
        }

        return matchingStrategies.getFirst();
    }
    
    /**
     * Obtiene todas las estrategias disponibles
     */
    public List<MercadoProcessingStrategy> getAllStrategies() {
        return strategies;
    }
    
    /**
     * Obtiene los nombres de todos los mercados soportados
     */
    public List<String> getSupportedMercados() {
        return strategies.stream()
            .map(MercadoProcessingStrategy::getMercadoName)
            .collect(Collectors.toList());
    }
    
    /**
     * Verifica si un mercado está soportado
     */
    public boolean isSupported(String mercadoName) {
        initializeStrategyMap();
        return strategyMap.containsKey(mercadoName.toLowerCase());
    }
    
    /**
     * Verifica si un RUT está soportado
     */
    public boolean isSupportedRut(String rut) {
        if (rut == null || rut.trim().isEmpty()) {
            return false;
        }
        
        return strategies.stream()
            .anyMatch(strategy -> strategy.canProcess(rut));
    }
}
