#!/bin/bash

# Script para compilación nativa de facturato-waller-spring con GraalVM
# Autor: YasmaniLedesmaValdez
# Nota: Para imagen Docker con Java 25, usar docker-build-native.sh

set -e

echo "🚀 Iniciando compilación nativa de facturato-waller-spring"
echo "📋 Java Version: $(java -version 2>&1 | head -n 1)"
echo "📋 Maven Version: $(mvn -version | head -n 1)"

# Verificar que estamos usando Java 21+
JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt "21" ]; then
    echo "❌ Error: Se requiere Java 21 o superior. Versión actual: $JAVA_VERSION"
    echo "💡 Asegúrate de tener GraalVM JDK 21+ instalado y configurado en JAVA_HOME"
    exit 1
fi

# Verificar que GraalVM está disponible
if ! command -v native-image &> /dev/null; then
    echo "❌ Error: native-image no encontrado"
    echo "💡 Instala GraalVM y ejecuta: gu install native-image"
    exit 1
fi

echo "✅ Verificaciones completadas"

# Limpiar compilaciones anteriores
echo "🧹 Limpiando compilaciones anteriores..."
mvn clean

# Compilar y empaquetar la aplicación
echo "📦 Compilando aplicación Java..."
mvn package -DskipTests -Pnative

# Verificar que el JAR se creó correctamente
if [ ! -f "target/facturato-waller-spring-1.1.0.jar" ]; then
    echo "❌ Error: JAR no encontrado en target/"
    exit 1
fi

echo "✅ JAR creado exitosamente"

# Compilar imagen nativa
echo "🔨 Iniciando compilación nativa (esto puede tomar varios minutos)..."
echo "⏰ Tiempo estimado: 5-10 minutos"

start_time=$(date +%s)

mvn native:compile -Pnative

end_time=$(date +%s)
duration=$((end_time - start_time))

# Verificar que el ejecutable nativo se creó
if [ -f "target/facturato-waller" ]; then
    echo "✅ Compilación nativa exitosa!"
    echo "⏱️  Tiempo de compilación: ${duration} segundos"
    
    # Mostrar información del ejecutable
    echo "📊 Información del ejecutable nativo:"
    ls -lh target/facturato-waller
    
    # Verificar que el ejecutable funciona
    echo "🧪 Verificando ejecutable nativo..."
    if ./target/facturato-waller --help > /dev/null 2>&1; then
        echo "✅ Ejecutable nativo funciona correctamente"
    else
        echo "⚠️  Advertencia: No se pudo verificar el ejecutable (normal si requiere configuración)"
    fi
    
    echo ""
    echo "🎉 ¡Compilación nativa completada exitosamente!"
    echo "📁 Ejecutable disponible en: target/facturato-waller"
    echo "🚀 Para ejecutar: ./target/facturato-waller"
    echo "🐳 Para crear imagen Docker: ./docker-build-native.sh"
    
else
    echo "❌ Error: Ejecutable nativo no encontrado en target/"
    echo "💡 Revisa los logs de compilación para más detalles"
    exit 1
fi
