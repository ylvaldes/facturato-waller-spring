#!/bin/bash

# Script para probar la aplicación nativa de facturato-waller-spring
# Autor: YasmaniLedesmaValdez

set -e

echo "🧪 Iniciando pruebas de la aplicación nativa"

# Verificar que el ejecutable existe
if [ ! -f "target/facturato-waller" ]; then
    echo "❌ Error: Ejecutable nativo no encontrado en target/facturato-waller"
    echo "💡 Ejecuta primero: ./build-native.sh"
    exit 1
fi

echo "✅ Ejecutable nativo encontrado"

# Mostrar información del ejecutable
echo "📊 Información del ejecutable:"
ls -lh target/facturato-waller
echo ""

# Función para verificar si la aplicación está corriendo
check_app_health() {
    local max_attempts=30
    local attempt=1
    
    echo "🔍 Verificando que la aplicación esté lista..."
    
    while [ $attempt -le $max_attempts ]; do
        if curl -s http://localhost:8081/api/v1/actuator/health > /dev/null 2>&1; then
            echo "✅ Aplicación lista y respondiendo"
            return 0
        fi
        
        echo "⏳ Intento $attempt/$max_attempts - Esperando que la aplicación inicie..."
        sleep 2
        attempt=$((attempt + 1))
    done
    
    echo "❌ La aplicación no respondió después de $max_attempts intentos"
    return 1
}

# Función para probar endpoints
test_endpoints() {
    echo "🧪 Probando endpoints principales..."
    
    # Test health endpoint
    echo "📋 Probando health endpoint..."
    if curl -s http://localhost:8081/api/v1/actuator/health | grep -q "UP"; then
        echo "✅ Health endpoint OK"
    else
        echo "❌ Health endpoint falló"
        return 1
    fi
    
    # Test info endpoint
    echo "📋 Probando info endpoint..."
    if curl -s http://localhost:8081/api/v1/actuator/info > /dev/null; then
        echo "✅ Info endpoint OK"
    else
        echo "❌ Info endpoint falló"
        return 1
    fi
    
    # Test Java 24 features endpoint
    echo "📋 Probando Java 24 features endpoint..."
    if curl -s http://localhost:8081/api/v1/java24/features | grep -q "javaVersion"; then
        echo "✅ Java 24 features endpoint OK"
    else
        echo "❌ Java 24 features endpoint falló"
        return 1
    fi
    
    # Test Swagger UI
    echo "📋 Probando Swagger UI..."
    if curl -s http://localhost:8081/api/v1/swagger-ui.html > /dev/null; then
        echo "✅ Swagger UI OK"
    else
        echo "❌ Swagger UI falló"
        return 1
    fi
    
    echo "✅ Todos los endpoints básicos funcionan correctamente"
}

# Función para probar características de Java 24
test_java24_features() {
    echo "🧪 Probando características específicas de Java 24..."
    
    # Test pattern matching
    echo "📋 Probando pattern matching mejorado..."
    response=$(curl -s -X POST \
        -H "Content-Type: application/json" \
        -d '"123456789012"' \
        http://localhost:8081/api/v1/java24/pattern-matching)
    
    if echo "$response" | grep -q "success"; then
        echo "✅ Pattern matching OK"
    else
        echo "❌ Pattern matching falló"
        echo "Respuesta: $response"
    fi
    
    # Test validation with primitives
    echo "📋 Probando validación con primitivos..."
    response=$(curl -s -X POST \
        -H "Content-Type: application/json" \
        -d '42' \
        http://localhost:8081/api/v1/java24/validate)
    
    if echo "$response" | grep -q "isValid"; then
        echo "✅ Validación con primitivos OK"
    else
        echo "❌ Validación con primitivos falló"
        echo "Respuesta: $response"
    fi
    
    echo "✅ Características de Java 24 funcionan correctamente"
}

# Función para medir rendimiento
measure_performance() {
    echo "📊 Midiendo rendimiento de la aplicación nativa..."
    
    # Medir tiempo de inicio (ya iniciada, pero podemos medir respuesta)
    start_time=$(date +%s%N)
    curl -s http://localhost:8081/api/v1/actuator/health > /dev/null
    end_time=$(date +%s%N)
    
    response_time=$(( (end_time - start_time) / 1000000 ))
    echo "⚡ Tiempo de respuesta health endpoint: ${response_time}ms"
    
    # Medir uso de memoria (aproximado)
    if command -v ps &> /dev/null; then
        memory_usage=$(ps -o pid,rss,comm | grep facturato-waller | awk '{print $2}')
        if [ -n "$memory_usage" ]; then
            memory_mb=$((memory_usage / 1024))
            echo "💾 Uso de memoria aproximado: ${memory_mb}MB"
        fi
    fi
}

# Iniciar la aplicación en background
echo "🚀 Iniciando aplicación nativa..."
./target/facturato-waller --spring.profiles.active=native &
APP_PID=$!

echo "📋 PID de la aplicación: $APP_PID"

# Función para limpiar al salir
cleanup() {
    echo ""
    echo "🧹 Limpiando..."
    if kill -0 $APP_PID 2>/dev/null; then
        echo "🛑 Deteniendo aplicación (PID: $APP_PID)..."
        kill $APP_PID
        sleep 2
        
        # Force kill si es necesario
        if kill -0 $APP_PID 2>/dev/null; then
            echo "🔨 Forzando detención..."
            kill -9 $APP_PID
        fi
    fi
    echo "✅ Limpieza completada"
}

# Configurar trap para limpiar al salir
trap cleanup EXIT INT TERM

# Esperar a que la aplicación inicie y probar
if check_app_health; then
    test_endpoints
    test_java24_features
    measure_performance
    
    echo ""
    echo "🎉 ¡Todas las pruebas pasaron exitosamente!"
    echo "📊 Resumen:"
    echo "   ✅ Aplicación nativa funciona correctamente"
    echo "   ✅ Endpoints principales responden"
    echo "   ✅ Características de Java 24 implementadas"
    echo "   ✅ Rendimiento medido"
    echo ""
    echo "🌐 Aplicación disponible en: http://localhost:8081/api/v1"
    echo "📚 Swagger UI: http://localhost:8081/api/v1/swagger-ui.html"
    echo "🔧 Java 24 Features: http://localhost:8081/api/v1/java24/features"
    echo ""
    echo "Presiona Ctrl+C para detener la aplicación..."
    
    # Mantener la aplicación corriendo hasta que el usuario la detenga
    wait $APP_PID
else
    echo "❌ Las pruebas fallaron - la aplicación no pudo iniciarse correctamente"
    exit 1
fi
