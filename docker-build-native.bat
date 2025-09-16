@echo off
REM Script para construir imagen Docker nativa de facturato-waller-spring
REM Autor: YasmaniLedesmaValdez

setlocal enabledelayedexpansion

echo 🐳 Iniciando construcción de imagen Docker nativa

REM Verificar que Docker está disponible
docker --version >nul 2>&1
if errorlevel 1 (
    echo ❌ Error: Docker no encontrado
    echo 💡 Instala Docker Desktop y asegúrate de que esté corriendo
    exit /b 1
)

REM Verificar que Docker está corriendo
docker info >nul 2>&1
if errorlevel 1 (
    echo ❌ Error: Docker no está corriendo
    echo 💡 Inicia Docker Desktop y vuelve a intentar
    exit /b 1
)

echo ✅ Docker verificado

REM Configurar variables
set IMAGE_NAME=facturato-waller
set IMAGE_TAG=native
set FULL_IMAGE_NAME=%IMAGE_NAME%:%IMAGE_TAG%

echo 📋 Construyendo imagen: %FULL_IMAGE_NAME%

REM Limpiar imágenes anteriores si existen
docker images | findstr "%IMAGE_NAME%.*%IMAGE_TAG%" >nul 2>&1
if not errorlevel 1 (
    echo 🧹 Eliminando imagen anterior...
    docker rmi "%FULL_IMAGE_NAME%" 2>nul
)

REM Construir imagen
echo 🔨 Iniciando construcción Docker (esto puede tomar 10-15 minutos)...
echo ⏰ La compilación nativa dentro del contenedor es más lenta

set start_time=%time%

docker build ^
    --file Dockerfile.native ^
    --tag "%FULL_IMAGE_NAME%" ^
    --progress=plain ^
    .

if errorlevel 1 (
    echo ❌ Error en la construcción de la imagen Docker
    exit /b 1
)

set end_time=%time%

echo ✅ Imagen Docker construida exitosamente!

REM Mostrar información de la imagen
echo 📊 Información de la imagen:
docker images "%FULL_IMAGE_NAME%"

echo.
echo 🎉 ¡Imagen Docker nativa lista!
echo 🚀 Para ejecutar: docker run -p 8081:8081 %FULL_IMAGE_NAME%
echo 🧪 Para probar: test-docker-native.bat
echo 📊 Para ver logs: docker run -p 8081:8081 %FULL_IMAGE_NAME%

pause
