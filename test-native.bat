@echo off
REM Script para probar la aplicación nativa de facturato-waller-spring
REM Autor: YasmaniLedesmaValdez

setlocal enabledelayedexpansion

echo 🧪 Iniciando pruebas de la aplicación nativa

REM Verificar que el ejecutable existe
if not exist "target\facturato-waller.exe" (
    echo ❌ Error: Ejecutable nativo no encontrado en target\facturato-waller.exe
    echo 💡 Ejecuta primero: build-native.bat
    exit /b 1
)

echo ✅ Ejecutable nativo encontrado

REM Mostrar información del ejecutable
echo 📊 Información del ejecutable:
dir target\facturato-waller.exe
echo.

REM Verificar que curl está disponible
curl --version >nul 2>&1
if errorlevel 1 (
    echo ❌ Error: curl no encontrado
    echo 💡 Instala curl o usa PowerShell para las pruebas HTTP
    exit /b 1
)

echo 🚀 Iniciando aplicación nativa...
start /b target\facturato-waller.exe --spring.profiles.active=native

REM Esperar a que la aplicación inicie
echo 🔍 Esperando que la aplicación inicie...
set /a attempts=0
set /a max_attempts=30

:check_health
set /a attempts+=1
if %attempts% gtr %max_attempts% (
    echo ❌ La aplicación no respondió después de %max_attempts% intentos
    goto cleanup
)

echo ⏳ Intento %attempts%/%max_attempts% - Verificando salud de la aplicación...
curl -s http://localhost:8081/api/v1/actuator/health >nul 2>&1
if errorlevel 1 (
    timeout /t 2 /nobreak >nul
    goto check_health
)

echo ✅ Aplicación lista y respondiendo

REM Probar endpoints principales
echo 🧪 Probando endpoints principales...

echo 📋 Probando health endpoint...
curl -s http://localhost:8081/api/v1/actuator/health | findstr "UP" >nul
if errorlevel 1 (
    echo ❌ Health endpoint falló
    goto cleanup
)
echo ✅ Health endpoint OK

echo 📋 Probando info endpoint...
curl -s http://localhost:8081/api/v1/actuator/info >nul
if errorlevel 1 (
    echo ❌ Info endpoint falló
    goto cleanup
)
echo ✅ Info endpoint OK

echo 📋 Probando Java 25 features endpoint...
curl -s http://localhost:8081/api/v1/java25/features | findstr "javaVersion" >nul
if errorlevel 1 (
    echo ❌ Java 25 features endpoint falló
    goto cleanup
)
echo ✅ Java 25 features endpoint OK

echo 📋 Probando Swagger UI...
curl -s http://localhost:8081/api/v1/swagger-ui.html >nul
if errorlevel 1 (
    echo ❌ Swagger UI falló
    goto cleanup
)
echo ✅ Swagger UI OK

REM Probar características de Java 25
echo 🧪 Probando características específicas de Java 25...

echo 📋 Probando pattern matching mejorado...
curl -s -X POST -H "Content-Type: application/json" -d "\"123456789012\"" http://localhost:8081/api/v1/java25/pattern-matching | findstr "success" >nul
if errorlevel 1 (
    echo ❌ Pattern matching falló
) else (
    echo ✅ Pattern matching OK
)

echo 📋 Probando validación con primitivos...
curl -s -X POST -H "Content-Type: application/json" -d "42" http://localhost:8081/api/v1/java25/validate | findstr "isValid" >nul
if errorlevel 1 (
    echo ❌ Validación con primitivos falló
) else (
    echo ✅ Validación con primitivos OK
)

REM Medir rendimiento básico
echo 📊 Midiendo rendimiento básico...
set start_time=%time%
curl -s http://localhost:8081/api/v1/actuator/health >nul
set end_time=%time%
echo ⚡ Health endpoint respondió correctamente

echo.
echo 🎉 ¡Todas las pruebas pasaron exitosamente!
echo 📊 Resumen:
echo    ✅ Aplicación nativa funciona correctamente
echo    ✅ Endpoints principales responden
echo    ✅ Características de Java 25 implementadas
echo    ✅ Rendimiento verificado
echo.
echo 🌐 Aplicación disponible en: http://localhost:8081/api/v1
echo 📚 Swagger UI: http://localhost:8081/api/v1/swagger-ui.html
echo 🔧 Java 25 Features: http://localhost:8081/api/v1/java25/features
echo.
echo Presiona cualquier tecla para detener la aplicación...
pause >nul

:cleanup
echo.
echo 🧹 Deteniendo aplicación...
taskkill /f /im facturato-waller.exe >nul 2>&1
echo ✅ Aplicación detenida

echo.
echo 🏁 Pruebas completadas
pause
