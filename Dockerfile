# Dockerfile para compilación JVM estándar con Java 21
# Autor: YasmaniLedesmaValdez

# Etapa 1: Compilación
FROM maven:3.9-eclipse-temurin-21 AS builder

# Crear directorio de trabajo
WORKDIR /workspace

# Copiar archivos de configuración de Maven primero (para cache de dependencias)
COPY pom.xml ./

# Descargar dependencias (se cachea si pom.xml no cambia)
RUN mvn dependency:go-offline -B || mvn dependency:go-offline -B

# Copiar código fuente
COPY src ./src

# Compilar aplicación
RUN mvn clean package -DskipTests

# Verificar que el JAR se creó
RUN ls -la target/*.jar

# Etapa 2: Imagen de runtime
FROM eclipse-temurin:21-jre

# Metadatos
LABEL maintainer="yasman05@gmail.com"
LABEL description="FacturatoWaller Spring Boot con Java 21"
LABEL version="1.1.0"
LABEL java.version="21"

# Crear usuario no-root
RUN groupadd -r spring && useradd -r -g spring spring

# Crear directorios necesarios
RUN mkdir -p /app/storage/pdfs /app/storage/excel /app/storage/temp /app/logs \
    && chown -R spring:spring /app

# Copiar el JAR desde la etapa de build
COPY --from=builder --chown=spring:spring /workspace/target/*.jar /app/app.jar

# Cambiar al usuario no-root
USER spring

# Configurar directorio de trabajo
WORKDIR /app

# Configurar variables de entorno
ENV SPRING_PROFILES_ACTIVE=docker
ENV SERVER_PORT=8081
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseG1GC"

# Variables de entorno para rutas de almacenamiento (configurables via docker-compose)
ENV FILE_STORAGE_BASE_PATH=/app/storage
ENV FILE_STORAGE_PDF_PATH=/app/storage/pdfs
ENV FILE_STORAGE_EXCEL_PATH=/app/storage/excel
ENV FILE_STORAGE_TEMP_PATH=/app/storage/temp
ENV LOGGING_FILE_NAME=/app/logs/facturato-waller.log

# Declarar volúmenes para persistencia de datos
VOLUME ["/app/storage", "/app/logs"]

# Exponer puerto
EXPOSE 8081

# Configurar health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8081/api/v1/actuator/health || exit 1

# Comando de inicio
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

