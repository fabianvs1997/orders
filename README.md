# Order Service

Microservicio REST para la gestión de órdenes de envío: creación, cambio de estado con validación del flujo, consulta por ID y listado con filtros.

**Stack:** Java 21 · Spring Boot 4.2 · Spring Data JPA · PostgreSQL · Flyway · springdoc-openapi (Swagger) · JUnit 5 + Mockito · JaCoCo

---

## 1. Requisitos previos

| Herramienta | Versión | Verificar con |
|---|---|---|
| JDK | 21 o superior | `java -version` |
| PostgreSQL | 14 o superior (o Docker) | `psql --version` / `docker --version` |
| Maven | No es necesario: el proyecto incluye Maven Wrapper (`mvnw`) | — |

---

## 2. Preparar la base de datos

El servicio necesita una base de datos PostgreSQL llamada `orders_db`. Las tablas **no** se crean a mano: Flyway ejecuta las migraciones de `src/main/resources/db/migration` automáticamente al arrancar.

**Opción A: PostgreSQL instalado localmente**

```sql
CREATE DATABASE orders_db;
```

**Opción B: Docker**

```bash
docker run -d --name orders-postgres \
  -e POSTGRES_DB=orders_db \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  postgres:16
```

---

## 3. Configuración

La configuración está en `src/main/resources/application.properties` y se puede sobrescribir con variables de entorno, sin modificar el código:

| Variable | Descripción | Valor por defecto |
|---|---|---|
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/orders_db` |
| `DB_USERNAME` | Usuario de la base de datos | `postgres` |
| `DB_PASSWORD` | Contraseña de la base de datos | valor definido en `application.properties` |
| `LOG_LEVEL` | Nivel de log del paquete `com.pase.orders` (`INFO`, `DEBUG`, ...) | `INFO` |

Ejemplo para usar las credenciales del contenedor de la opción B:

```bash
# Linux / macOS / Git Bash
export DB_PASSWORD=postgres
```

```powershell
# Windows PowerShell
$env:DB_PASSWORD = "postgres"
```

---

## 4. Ejecutar el proyecto

Desde la raíz del proyecto (donde está `pom.xml`):

```bash
# Linux / macOS / Git Bash
./mvnw spring-boot:run
```

```powershell
# Windows (PowerShell o CMD)
.\mvnw.cmd spring-boot:run
```

Alternativa, generar el JAR y ejecutarlo:

```bash
./mvnw clean package -DskipTests
java -jar target/order-service-0.0.1-SNAPSHOT.jar
```

El servicio queda disponible en **http://localhost:8080**.

### Verificar que está arriba

| Recurso | URL |
|---|---|
| Health check | http://localhost:8080/actuator/health |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8080/v3/api-docs |

---

## 5. API

Base path: `/api/v1/orders`

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| `POST` | `/api/v1/orders` | Crear una nueva orden (estado inicial `CREATED`) | `201`, `400` |
| `PATCH` | `/api/v1/orders/{id}/status` | Cambiar el estado de una orden | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/orders/{id}` | Consultar una orden por ID | `200`, `400`, `404` |
| `GET` | `/api/v1/orders` | Listar órdenes con filtros opcionales | `200`, `400` |

### Flujo de estados

```
CREATED ──► IN_TRANSIT ──► DELIVERED
   │             │
   └──► CANCELLED ◄┘
```

- `CREATED` → `IN_TRANSIT` o `CANCELLED`
- `IN_TRANSIT` → `DELIVERED` o `CANCELLED`
- `DELIVERED` y `CANCELLED` son estados finales.

Cualquier otra transición responde `409 Conflict`.

### Filtros del listado

Todos son opcionales y se pueden combinar.

| Parámetro | Formato | Comportamiento |
|---|---|---|
| `status` | `CREATED`, `IN_TRANSIT`, `DELIVERED`, `CANCELLED` | Coincidencia exacta |
| `fromDate` | `yyyy-MM-dd` | Órdenes creadas desde ese día (inclusive, UTC) |
| `toDate` | `yyyy-MM-dd` | Órdenes creadas hasta ese día (inclusive, UTC) |
| `origin` | texto | Contiene el texto, sin distinguir mayúsculas |
| `destination` | texto | Contiene el texto, sin distinguir mayúsculas |

Los resultados se ordenan por fecha de creación descendente. Si `fromDate` es posterior a `toDate` se responde `400`.

### Ejemplos

```bash
# Crear una orden
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"origin": "Lima", "destination": "Cusco"}'

# Cambiar el estado
curl -X PATCH http://localhost:8080/api/v1/orders/{id}/status \
  -H "Content-Type: application/json" \
  -d '{"status": "IN_TRANSIT"}'

# Consultar por ID
curl http://localhost:8080/api/v1/orders/{id}

# Listar con filtros
curl "http://localhost:8080/api/v1/orders?status=IN_TRANSIT&origin=lima&fromDate=2026-12-01&toDate=2026-12-31"
```

Ejemplo de respuesta:

```json
{
  "id": "3f6c1a2e-8b1d-4c3a-9a63-2f1f0c9e7d10",
  "status": "CREATED",
  "origin": "Lima",
  "destination": "Cusco",
  "createdAt": "2026-12-01T15:30:00Z",
  "updatedAt": "2026-12-01T15:30:00Z"
}
```

Los errores siguen el formato estándar `ProblemDetail` (RFC 9457):

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Cannot change status from CREATED to DELIVERED",
  "instance": "/api/v1/orders/3f6c1a2e-8b1d-4c3a-9a63-2f1f0c9e7d10/status"
}
```

---

## 6. Pruebas

### Pruebas unitarias y cobertura

```bash
./mvnw test        # ejecuta las pruebas y genera el reporte de cobertura
./mvnw verify      # además exige la cobertura mínima (90% líneas, 85% ramas)
```

En Windows usar `.\mvnw.cmd` en lugar de `./mvnw`.

- Reporte de cobertura: `target/site/jacoco/index.html`
- `OrdersApplicationTests` levanta el contexto completo de Spring, por lo que **requiere la base de datos activa** (sección 2). Para ejecutar solo las pruebas que no dependen de ella:

  ```bash
  ./mvnw test -Dtest='!OrdersApplicationTests'
  ```

### Colección de Postman

En la carpeta `postman/` hay un circuito end-to-end contra el servicio en ejecución:

- `orders-service.postman_collection.json`: creación, validaciones, consultas, transiciones válidas e inválidas y filtros.
- `orders-service-local.postman_environment.json`: entorno con `baseUrl = http://localhost:8080`.

Desde Postman: importar ambos archivos, seleccionar el entorno *Order Service - Local* y ejecutar la colección **en orden** con el Collection Runner.

Desde la línea de comandos con [Newman](https://www.npmjs.com/package/newman):

```bash
npx newman run postman/orders-service.postman_collection.json \
  -e postman/orders-service-local.postman_environment.json
```

La colección crea sus propias órdenes en cada corrida, así que puede ejecutarse varias veces sobre la misma base de datos.

---

## 7. Logs y monitoreo

- Cada petición recibe un identificador `requestId`, que aparece en todas sus líneas de log y se devuelve en el header `X-Request-Id`. Si el cliente envía ese header con un valor válido, se reutiliza.
- Se registra el inicio y fin de cada petición (método, ruta, status y duración) y cada operación de negocio (creación, cambio de estado, consultas).
- Niveles: `INFO` para operaciones correctas, `WARN` para errores del cliente (4xx) y `ERROR` con stack trace para fallos inesperados (5xx).
- Para más detalle, arrancar con `LOG_LEVEL=DEBUG`.

Ejemplo:

```
INFO  [3f2c9a1e-...] RequestIdFilter  : HTTP request started method=PATCH path=/api/v1/orders/7b1.../status
INFO  [3f2c9a1e-...] OrderServiceImpl : Changing order status orderId=7b1... targetStatus=IN_TRANSIT
INFO  [3f2c9a1e-...] OrderServiceImpl : Order status changed orderId=7b1... from=CREATED to=IN_TRANSIT
INFO  [3f2c9a1e-...] RequestIdFilter  : HTTP request finished method=PATCH path=... status=200 durationMs=14
```

Para rastrear un problema reportado, buscar en los logs el valor de `X-Request-Id` de la respuesta.

---

## 8. Estructura del proyecto

```
src/main/java/com/pase/orders
├── controller/   Endpoints REST
├── service/      Interfaz del servicio y su implementación (impl/)
├── repository/   Acceso a datos (JPA) y filtros dinámicos (Specifications)
├── entity/       Entidad Order y enum OrderStatus con las reglas de transición
├── request/      DTOs de entrada con validaciones
├── response/     DTOs de salida
├── exception/    Excepciones de negocio y manejador global de errores
└── logging/      Filtro de requestId y sanitización de logs

src/main/resources
├── application.properties
└── db/migration/  Migraciones Flyway
```

---

## 9. Problemas comunes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `Connection refused` al arrancar | PostgreSQL no está corriendo o el puerto es distinto | Iniciar PostgreSQL o ajustar `DB_URL` |
| `password authentication failed` | Credenciales incorrectas | Definir `DB_USERNAME` y `DB_PASSWORD` |
| `database "orders_db" does not exist` | La base no fue creada | Ejecutar `CREATE DATABASE orders_db;` |
| `Port 8080 was already in use` | Otro proceso usa el puerto | Arrancar con `--server.port=8081` (por ejemplo `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`) |
| `invalid target release: 21` | JDK anterior a 21 | Instalar JDK 21 y configurar `JAVA_HOME` |
