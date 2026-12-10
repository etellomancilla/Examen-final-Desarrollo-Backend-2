# Backend Clínica Veterinaria PetSalud

API REST (Spring Boot 3.3 · Java 17+) de la Clínica Veterinaria **PetSalud**:
- **Documentación OpenAPI:** con springdoc-openapi, Swagger UI interactivo y contrato exportable para Postman.
- **Navegación HATEOAS:** Spring HATEOAS en formato HAL, con enlaces que cambian según el estado del recurso y el rol del usuario.
- **Seguridad:** autenticación con JWT y autorización por rol (`CLIENTE`, `VETERINARIO`, `ADMIN`).
- **Pruebas:** 244 pruebas automatizadas.

> Actividad sumativa — Desarrollo Backend II (PBY2202), semana 8:
> *Implementando de forma avanzada documentación en Microservicios con OpenAPI y HATEOAS.*

## Resultados

| Indicador | Valor |
|---|---|
| Endpoints documentados con `@Operation` y `@ApiResponses` | **52 de 52** (34 rutas) |
| Contrato `/v3/api-docs` | OpenAPI 3.0.1 válido (`openapi-spec-validator`) e importable en Postman |
| Endpoints con respuestas HATEOAS (`EntityModel` / `CollectionModel`) | Todos los que devuelven recursos |
| Colección Postman (`postman/`) | 25 peticiones, 49 aserciones, 0 fallos |
| Pruebas automatizadas (`./mvnw verify`) | **244**: 0 fallos, 0 errores |
| Cobertura de líneas (JaCoCo) | **100 %** (825/825) |
| Cobertura de ramas | **94,2 %** (277/294) |

## Requisitos

- JDK 17 o superior (probado con JDK 24). No hace falta instalar Maven: se usa `./mvnw`.
- MySQL 8 para ejecutar la aplicación (las pruebas usan H2 en memoria).

## Ejecutar la aplicación

```bash
export DB_USERNAME=root DB_PASSWORD=******
export JWT_SECRET='una-clave-larga-y-aleatoria-de-32+-caracteres'   # obligatoria
export ADMIN_EMAIL=admin@petsalud.cl ADMIN_PASSWORD=AdminPetSalud2026 # crea el primer ADMIN si la BD está vacía
./mvnw spring-boot:run
```

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Contrato OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| Punto de entrada HATEOAS | http://localhost:8080/api |

En Swagger UI:
1. Ejecuta `POST /api/auth/login` y copia el `token` de la respuesta.
2. Presiona **Authorize** y pega el token, sin la palabra "Bearer".
3. Prueba los endpoints protegidos.

## Documentación OpenAPI

- **Recursos y endpoints:** cada controlador tiene un `@Tag`, y cada endpoint `@Operation` (resumen y descripción), `@ApiResponses` con todos sus códigos y `@Parameter` con ejemplo.
- **Ejemplos:** entidades y DTO llevan `@Schema` con descripción y ejemplo, así que Swagger muestra cuerpos realistas. Cita, Venta y Expediente incluyen además ejemplos completos de respuesta HAL.
- **Seguridad:** el esquema `bearerAuth` (JWT) se aplica a todo; `login`, `registro` y `GET /api` están marcados como públicos.
- **Errores:** `OpenApiConfig` agrega 401 y 403 a toda operación protegida y asigna el esquema `ErrorResponse` a todos los errores.
- **Validación automática:** `ContratoOpenApiTest` verifica el contrato en cada build. Revisa que todo endpoint tenga resumen, tag y respuesta 2xx; que los protegidos documenten 401 y 403; que los errores usen `ErrorResponse`, y que las respuestas HAL incluyan `_links`.

Exportar el contrato e importarlo en Postman:

```bash
curl http://localhost:8080/v3/api-docs -o petsalud-openapi.json   # copia actual en docs/petsalud-openapi.json
# Postman: Import > seleccionar el archivo > "OpenAPI 3.0" > se genera una colección con las 52 peticiones
```

## HATEOAS

Las respuestas usan HAL (`application/hal+json`): cada recurso trae en `_links` las rutas relacionadas y las acciones disponibles. Por ejemplo, `GET /api/citas/1` visto por un veterinario:

```json
{
  "id": 1, "fechaHora": "2026-12-20T10:30:00", "estado": "AGENDADA", "motivo": "Control anual",
  "_links": {
    "self":               { "href": "http://localhost:8080/api/citas/1" },
    "mascota":            { "href": "http://localhost:8080/api/mascotas/1" },
    "citas-mascota":      { "href": "http://localhost:8080/api/citas/mascota/1" },
    "expediente-mascota": { "href": "http://localhost:8080/api/expedientes/mascota/1" },
    "agenda-veterinario": { "href": "http://localhost:8080/api/citas/veterinario/2" },
    "completar":          { "href": "http://localhost:8080/api/citas/1/estado?estado=COMPLETADA" },
    "cancelar":           { "href": "http://localhost:8080/api/citas/1" },
    "citas":              { "href": "http://localhost:8080/api/citas" }
  }
}
```

- **Según el estado:** `completar` y `cancelar` solo aparecen mientras la cita está AGENDADA. Lo mismo ocurre con `canjear` (solo si hay saldo de puntos) y `marcar-leida` (solo en notificaciones no leídas).
- **Según el rol:** a un CLIENTE no se le ofrecen enlaces que le responderían 403 (expediente, agenda del veterinario, colecciones completas).
- **Colecciones:** vienen en `_embedded` con nombres claros (`citas`, `ventas`, `expedientes`…) y su propio `self`.
- **Altas:** los `POST` responden `201 Created` con la cabecera `Location` apuntando al nuevo recurso.

| Recurso | Enlaces |
|---|---|
| Cita | self, mascota, citas-mascota, expediente-mascota, agenda-veterinario, completar, cancelar, citas |
| Expediente | self, mascota, historial-mascota, citas-mascota, expedientes |
| Mascota | self, mascotas-propietario, citas, agendar-cita, expediente, mascotas |
| Venta | self, producto (uno por producto), ventas-cliente, saldo-puntos, ventas |
| Producto | self, misma-categoria, productos (+ stock-bajo en la colección para ADMIN) |
| Recompensa / saldo | self, movimientos-usuario, saldo, canjear, recompensas |
| `GET /api` | login, registro, swagger-ui, documentacion-openapi y las colecciones permitidas al rol |

## Pruebas

```bash
./mvnw clean verify     # 244 pruebas + reportes + control de cobertura mínima (80 %)
```

| Reporte | Ubicación |
|---|---|
| Resultados (Surefire) | `target/reports/surefire.html`, `target/surefire-reports/` |
| Cobertura (JaCoCo) | `target/site/jacoco/index.html` |
| Contrato exportado por las pruebas | `target/openapi/petsalud-openapi.json` |

Colección de Postman: importar `postman/PetSalud.postman_collection.json` y ejecutarla con la aplicación corriendo (**Run collection**). Recorre la API siguiendo los enlaces HATEOAS y verifica códigos, enlaces y contratos. Por consola:

```bash
npx newman run postman/PetSalud.postman_collection.json
```

## Estructura

```
src/main/java/com/petsalud/backendpetsalud
├── config/       OpenApiConfig (contrato, seguridad, errores comunes), EjemplosOpenApi
├── controller/   Controladores REST documentados con OpenAPI (+ ApiRootController: GET /api)
├── dto/          CitaRequest, ExpedienteRequest, VentaRequest, CanjeRequest, SaldoPuntos, ErrorResponse, Login*
├── entity/       Entidades JPA con @Schema y @Relation
├── exception/    GlobalExceptionHandler (400/403/404/409 con ErrorResponse)
├── hateoas/      Ensambladores de enlaces por entidad y Permisos (rol del usuario actual)
├── repository/   Spring Data JPA
├── security/     Spring Security + JWT
└── service/      Lógica de negocio
docs/petsalud-openapi.json            Contrato exportado desde /v3/api-docs
postman/PetSalud.postman_collection.json
```

## Integrantes

- Enrique Tello Mancilla
- Felipe Bustamante Latorre

Analista Programador Computacional · Profesor: Marcelo Zepeda
