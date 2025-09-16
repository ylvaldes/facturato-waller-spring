# FacturatoWaller Spring Boot

Sistema moderno de procesamiento de PDFs de mercados uruguayos construido con Spring Boot 3.x, utilizando patrones de diseño Strategy y Factory para un procesamiento escalable y mantenible.

## 🚀 Características

- **Spring Boot 3.5.5** con Java 21
- **Patrón Strategy** para procesamiento específico por mercado
- **Patrón Factory** para selección automática de estrategias
- **API REST** completa con documentación OpenAPI
- **Procesamiento asíncrono** y en lote
- **WebClient reactivo** para llamadas HTTP
- **Configuración externalizada** por mercado
- **Manejo robusto de errores**
- **Logging estructurado**
- **Validación de datos**

## 🏗️ Arquitectura

### Patrones de Diseño Implementados

1. **Strategy Pattern**: Cada mercado tiene su propia estrategia de procesamiento
2. **Factory Pattern**: Selección automática de estrategia basada en RUT
3. **Template Method**: Flujo común de procesamiento con pasos específicos
4. **Dependency Injection**: Gestión de dependencias con Spring

### Estructura del Proyecto

```
src/main/java/com/ylvaldes/facturatowaller/
├── FacturatoWallerApplication.java     # Clase principal
├── config/                             # Configuraciones
│   ├── MercadoProperties.java         # Propiedades de mercados
│   ├── FileStorageProperties.java     # Configuración de archivos
│   └── WebClientConfig.java           # Configuración HTTP
├── controller/                         # Controladores REST
│   └── PdfProcessingController.java   # API endpoints
├── dto/                               # Data Transfer Objects
│   ├── PdfRequestDto.java            # DTO de petición
│   └── ProcessingResultDto.java      # DTO de resultado
├── service/                           # Servicios de negocio
│   └── PdfProcessingService.java     # Servicio principal
├── strategy/                          # Patrón Strategy
│   ├── MercadoProcessingStrategy.java # Interfaz Strategy
│   ├── AbstractMercadoStrategy.java  # Implementación base
│   └── impl/                         # Implementaciones específicas
│       ├── TataMercadoStrategy.java
│       └── McDonaldsMercadoStrategy.java
├── factory/                           # Patrón Factory
│   └── MercadoStrategyFactory.java   # Factory de estrategias
└── exception/                         # Manejo de excepciones
    └── GlobalExceptionHandler.java   # Handler global
```

## 🛠️ Tecnologías

- **Spring Boot 3.5.5** - Framework principal
- **Spring WebFlux** - Cliente HTTP reactivo
- **Apache PDFBox 3.0.3** - Procesamiento de PDFs
- **Apache POI 5.3.0** - Generación de Excel
- **SpringDoc OpenAPI 2.8.0** - Documentación API
- **Jackson** - Serialización JSON
- **Lombok** - Reducción de boilerplate
- **SLF4J + Logback** - Logging
- **Maven** - Gestión de dependencias

## 🚦 Inicio Rápido

### Prerrequisitos

- Java 21 o superior
- Maven 3.9+

### Instalación

1. **Clonar el repositorio**
```bash
git clone <repository-url>
cd facturato-waller-spring
```

2. **Configurar propiedades**
```bash
# Editar src/main/resources/application.yml
# Actualizar URLs de APIs reales
```

3. **Compilar y ejecutar**
```bash
mvn clean install
mvn spring-boot:run
```

4. **Verificar funcionamiento**
```bash
curl http://localhost:8080/api/v1/pdf/health
```

## 📋 Configuración

### application.yml

```yaml
mercados:
  apis:
    tata:
      url: "https://api.tata.com.uy/consulta-e-ticket/pdf"
      timeout: 30000
      retry-attempts: 3
    mcdonalds:
      url: "https://api.rondanet.com/cfe/consulta/pdf"
      timeout: 30000
      retry-attempts: 3

file:
  storage:
    base-path: "./storage"
    pdf-path: "${file.storage.base-path}/pdfs"
    excel-path: "${file.storage.base-path}/excel"
```

## 🔌 API Endpoints

### Procesamiento de PDFs

```http
POST /api/v1/pdf/process
Content-Type: application/json

{
  "rut": "210003270017",
  "tipoCFE": "101",
  "serie": "UK",
  "numero": "5237554",
  "total": "238.0",
  "codigoSeguridad": "cxmzGt"
}
```

### Procesamiento Asíncrono

```http
POST /api/v1/pdf/process/async
```

### Procesamiento en Lote

```http
POST /api/v1/pdf/process/batch
Content-Type: application/json

[
  {
    "rut": "210003270017",
    "serie": "QO",
    "numero": "750203",
    "total": "562",
    "codigoSeguridad": "UCSjof"
  }
]
```

### Procesamiento de Datos Pendientes (Replica LeerPDF.main())

```http
# Procesar todos los datos pendientes desde API externa (replica LeerPDF.main())
POST /api/v1/batch/process-pending

# Procesar de forma asíncrona
POST /api/v1/batch/process-pending/async

# Ver datos pendientes sin procesar
GET /api/v1/batch/pending-data

# Verificar estado de API externa
GET /api/v1/batch/external-api/status

# Obtener información de API externa
GET /api/v1/batch/external-api/info

# Actualizar estado manualmente
PUT /api/v1/batch/update-status/{id}
```

### Información del Sistema

```http
GET /api/v1/pdf/mercados              # Mercados soportados
GET /api/v1/pdf/rut/{rut}/supported   # Verificar RUT
GET /api/v1/pdf/health                # Health check
```

## 🏪 Mercados Soportados

| Mercado | RUT | Estrategia | Notas |
|---------|-----|------------|-------|
| Tata | 210003270017 | TataMercadoStrategy | Supermercado |
| McDonald's | 211319220018 | McDonaldsMercadoStrategy | Comida rápida |
| Disco | 214844360018 | DiscoMercadoStrategy | Supermercado |
| Devoto | 214844360018 | DevotoMercadoStrategy | Supermercado (mismo RUT que Disco) |
| Sluckis | 215058860011 | SluckisMercadoStrategy | Mercado Natural |

### 📝 Nota sobre Disco/Devoto
Disco y Devoto comparten el mismo RUT (214844360018). Para procesarlos correctamente:

- **Automático**: El sistema selecciona la primera estrategia disponible
- **Con preferencia**: Usa el endpoint `/process/preference/{mercado}` para especificar cuál usar

## 🔧 Agregar Nuevo Mercado

1. **Crear estrategia específica**
```java
@Component
public class DiscoMercadoStrategy extends AbstractMercadoStrategy {
    private static final String RUT_DISCO = "214844360018";
    
    @Override
    public String getMercadoName() { return "disco"; }
    
    @Override
    public boolean canProcess(String rut) { return RUT_DISCO.equals(rut); }
    
    @Override
    public ProcessingResultDto processPdf(String pdfFilePath, PdfRequestDto request) {
        // Implementación específica para Disco
    }
}
```

2. **Agregar configuración**
```yaml
mercados:
  apis:
    disco:
      url: "https://api.disco.com.uy/pdf"
      timeout: 30000
```

3. **Spring automáticamente detectará y registrará la nueva estrategia**

## 🧪 Testing

```bash
# Ejecutar tests
mvn test

# Test con cobertura
mvn test jacoco:report
```

## 📊 Monitoreo

### Actuator Endpoints

- `/actuator/health` - Estado de la aplicación
- `/actuator/metrics` - Métricas de rendimiento
- `/actuator/info` - Información de la aplicación

### Logs

```bash
# Ver logs en tiempo real
tail -f logs/facturato-waller.log

# Logs por nivel
grep "ERROR" logs/facturato-waller.log
```

## 🚀 Despliegue

### Perfil de Producción

```bash
mvn clean package -Pprod
java -jar target/facturato-waller-spring-1.0.0.jar --spring.profiles.active=prod
```

### Docker (Opcional)

```dockerfile
FROM openjdk:21-jre-slim
COPY target/facturato-waller-spring-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

## 🤝 Contribución

1. Fork el proyecto
2. Crear rama feature (`git checkout -b feature/nueva-funcionalidad`)
3. Commit cambios (`git commit -am 'Agregar nueva funcionalidad'`)
4. Push a la rama (`git push origin feature/nueva-funcionalidad`)
5. Crear Pull Request

## 📝 Licencia

Este proyecto está bajo la Licencia MIT - ver el archivo [LICENSE](LICENSE) para detalles.

## 👥 Autores

- **Yasmani Ledesma Valdez** - *Desarrollo inicial* - [@ylvaldes](https://github.com/ylvaldes)

## 🙏 Agradecimientos

- Equipo de desarrollo original
- Comunidad Spring Boot
- Contribuidores del proyecto
