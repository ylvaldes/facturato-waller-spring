@echo off
REM Script para compilación nativa de facturato-waller-spring con GraalVM
REM Autor: YasmaniLedesmaValdez
REM Nota: Para imagen Docker con Java 25, usar docker-build-native.bat

setlocal enabledelayedexpansion

echo 🚀 Iniciando compilación nativa de facturato-waller-spring

REM Verificar Java 21+
echo 📋 Verificando versión de Java...
java -version 2>&1 | findstr /R "21 22 23 24 25" >nul
if errorlevel 1 (
    echo ❌ Error: Se requiere Java 21 o superior
    echo 💡 Asegúrate de tener GraalVM JDK 21+ instalado y configurado en JAVA_HOME
    exit /b 1
)

REM Verificar Maven
echo 📋 Verificando Maven...
mvn -version >nul 2>&1
if errorlevel 1 (
    echo ❌ Error: Maven no encontrado
    echo 💡 Instala Maven y agrégalo al PATH
    exit /b 1
)

REM Verificar native-image
echo 📋 Verificando GraalVM native-image...
native-image --version >nul 2>&1
if errorlevel 1 (
    echo ❌ Error: native-image no encontrado
    echo 💡 Instala GraalVM y ejecuta: gu install native-image
    exit /b 1
)

echo ✅ Verificaciones completadas

REM Limpiar compilaciones anteriores
echo 🧹 Limpiando compilaciones anteriores...
mvn clean
if errorlevel 1 (
    echo ❌ Error en mvn clean
    exit /b 1
)

REM Compilar y empaquetar la aplicación
echo 📦 Compilando aplicación Java...
mvn package -DskipTests -Pnative
if errorlevel 1 (
    echo ❌ Error en compilación Java
    exit /b 1
)

REM Verificar que el JAR se creó correctamente
if not exist "target\facturato-waller-spring-1.1.0.jar" (
    echo ❌ Error: JAR no encontrado en target\
    exit /b 1
)

echo ✅ JAR creado exitosamente

REM Compilar imagen nativa
echo 🔨 Iniciando compilación nativa (esto puede tomar varios minutos)...
echo ⏰ Tiempo estimado: 5-10 minutos
echo ⚠️  NOTA: En Windows se requiere Visual Studio 2022 con "Desktop development with C++"

set start_time=%time%

mvn native:compile -Pnative
if errorlevel 1 (
    echo ❌ Error en compilación nativa
    echo 💡 Asegúrate de tener Visual Studio 2022 instalado con "Desktop development with C++"
    echo 💡 O usa Docker: docker-build-native.bat
    exit /b 1
)

set end_time=%time%

REM Verificar que el ejecutable nativo se creó
if exist "target\facturato-waller.exe" (
    echo ✅ Compilación nativa exitosa!
    
    REM Mostrar información del ejecutable
    echo 📊 Información del ejecutable nativo:
    dir target\facturato-waller.exe
    
    echo.
    echo 🎉 ¡Compilación nativa completada exitosamente!
    echo 📁 Ejecutable disponible en: target\facturato-waller.exe
    echo 🚀 Para ejecutar: target\facturato-waller.exe
    echo 🐳 Para crear imagen Docker: docker-build-native.bat
    
) else (
    echo ❌ Error: Ejecutable nativo no encontrado en target\
    echo 💡 Revisa los logs de compilación para más detalles
    exit /b 1
)

pause
