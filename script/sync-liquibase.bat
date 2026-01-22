@echo off
REM Script para sincronizar Liquibase con la base de datos existente

echo.
echo Sincronizando changesets con la base de datos...
echo Esto marcara todos los changesets como ejecutados sin aplicarlos realmente.
echo.

mvn liquibase:changelogSync

echo.
echo Verificando estado despues de la sincronizacion...
mvn liquibase:status

echo.
echo Sincronizacion completada.
pause
