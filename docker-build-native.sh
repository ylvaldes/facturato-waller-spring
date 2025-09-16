#!/bin/bash

# Script para construir imagen Docker nativa de facturato-waller-spring
# Autor: YasmaniLedesmaValdez

set -e

echo "🐳 Iniciando construcción de imagen Docker nativa"

# Verificar que Docker está disponible
if ! command -v docker &> /dev/null; then
    echo "❌ Error: Docker no encontrado"
    echo "💡 Instala Docker y asegúrate de que esté corriendo"
    exit 1
fi

# Verificar que Docker está corriendo
if ! docker info > /dev/null 2>&1; then
    echo "❌ Error: Docker no está corriendo"
    echo "💡 Inicia Docker y vuelve a intentar"
    exit 1
fi

echo "✅ Docker verificado"

# Configurar variables
IMAGE_NAME="facturato-waller"
IMAGE_TAG="native"
FULL_IMAGE_NAME="${IMAGE_NAME}:${IMAGE_TAG}"

echo "📋 Construyendo imagen: $FULL_IMAGE_NAME"

# Limpiar imágenes anteriores si existen
if docker images | grep -q "$IMAGE_NAME.*$IMAGE_TAG"; then
    echo "🧹 Eliminando imagen anterior..."
    docker rmi "$FULL_IMAGE_NAME" || true
fi

# Construir imagen
echo "🔨 Iniciando construcción Docker (esto puede tomar 10-15 minutos)..."
echo "⏰ La compilación nativa dentro del contenedor es más lenta"

start_time=$(date +%s)

docker build \
    --file Dockerfile.native \
    --tag "$FULL_IMAGE_NAME" \
    --progress=plain \
    .

end_time=$(date +%s)
duration=$((end_time - start_time))

if [ $? -eq 0 ]; then
    echo "✅ Imagen Docker construida exitosamente!"
    echo "⏱️  Tiempo de construcción: ${duration} segundos"
    
    # Mostrar información de la imagen
    echo "📊 Información de la imagen:"
    docker images "$FULL_IMAGE_NAME"
    
    # Obtener tamaño de la imagen
    image_size=$(docker images --format "table {{.Size}}" "$FULL_IMAGE_NAME" | tail -n 1)
    echo "💾 Tamaño de la imagen: $image_size"
    
    echo ""
    echo "🎉 ¡Imagen Docker nativa lista!"
    echo "🚀 Para ejecutar: docker run -p 8081:8081 $FULL_IMAGE_NAME"
    echo "🧪 Para probar: ./test-docker-native.sh"
    echo "📊 Para ver logs: docker run -p 8081:8081 $FULL_IMAGE_NAME"
    
else
    echo "❌ Error en la construcción de la imagen Docker"
    exit 1
fi
