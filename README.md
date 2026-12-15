# PetSalud · Backend de microservicios

Backend de la **Clínica Veterinaria PetSalud** (4 sucursales en la Región Metropolitana y Valparaíso), construido como
microservicios con Spring Boot 3.3, Spring Cloud Gateway, Spring Security + JWT, OpenAPI y HATEOAS.

> Evaluación Final Transversal, Desarrollo Backend II (PBY2202)
> Equipo: **Enrique Tello Mancilla** y **Felipe Bustamante Latorre**

**Video de presentación:** _(enlace al video en Kaltura)_

## Arquitectura

```mermaid
flowchart LR
    C[Cliente web / móvil / Postman] -->|HTTPS + JWT| G[api-gateway :8080]
    G --> U[ms-usuarios :8081<br/>identidad, roles, mascotas,<br/>privacidad]
    G --> K[ms-clinica :8082<br/>citas, historial médico,<br/>recordatorios]
    G --> M[ms-comercial :8083<br/>catálogo, stock por sucursal,<br/>ventas, pedidos, reportes]
    G --> F[ms-fidelizacion :8084<br/>puntos, canje,<br/>notificaciones, campañas]
    K -. token de servicio .-> U
    K -. puntos y recordatorios .-> F
    M -. valida cliente .-> U
    M -. puntos por compra .-> F
    F -. destinatarios .-> U
```

| Módulo | Puerto | Responsabilidad |
|---|---|---|
| `api-gateway` | 8080 | Punto de entrada único, enrutamiento, circuit breaker por servicio (503 si uno no responde), id de correlación, CORS y Swagger UI unificado. No publica `/api/internal/**` |
| `ms-usuarios` | 8081 | Login (JWT), registro con consentimiento, usuarios y roles, mascotas, derechos ARCO (Ley 19.628 / 21.719) |
| `ms-clinica` | 8082 | Agenda según disponibilidad, historial médico (vacunas, diagnósticos, tratamientos, laboratorio), auditoría de accesos, recordatorios automáticos |
| `ms-comercial` | 8083 | Catálogo, stock por sucursal, ventas atómicas, órdenes de compra automáticas a proveedores, reportes de demanda y tendencias |
| `ms-fidelizacion` | 8084 | Puntos por compras y servicios, canje, notificaciones, campañas (respeta la oposición a promociones) |
| `petsalud-common` | - | Librería compartida: JWT, filtro de seguridad, errores uniformes, OpenAPI común, cliente REST entre servicios |
| `reporte-cobertura` | - | Reporte JaCoCo agregado de todos los módulos |

Cada microservicio valida el JWT por su cuenta (el gateway no es el único control). La comunicación entre servicios usa
`/api/internal/**` con un token de servicio de 5 minutos (rol `SERVICIO`); esas rutas no son accesibles desde el gateway.

## Ejecutar

**Requisitos:** JDK 17 o superior (probado con JDK 24). Maven no es necesario: se usa `./mvnw`.
Por defecto cada servicio usa H2 en memoria con datos de demostración; con `SPRING_PROFILES_ACTIVE=mysql` usa MySQL.

```bash
./iniciar-todo.sh                    # macOS / Linux: compila si hace falta y levanta los 5 servicios
./detener-todo.sh
./detener-todo.sh ms-fidelizacion    # detiene un servicio (para probar la resiliencia) ...
./iniciar-todo.sh ms-fidelizacion    # ... y lo vuelve a levantar con la misma clave JWT
```

```powershell
powershell -ExecutionPolicy Bypass -File .\iniciar-todo.ps1   # Windows
```

- API: <http://localhost:8080/api> (punto de entrada HATEOAS)
- Swagger UI unificado: <http://localhost:8080/swagger-ui.html> (selector con los 4 servicios)

Todos los servicios deben compartir la variable `JWT_SECRET` (mínimo 32 caracteres); el script genera una aleatoria si no
está definida. Para levantar un servicio desde IntelliJ, agregar `JWT_SECRET` en *Run Configuration → Environment variables*.

### Usuarios de demostración

| Rol | Email | Contraseña |
|---|---|---|
| ADMIN (gerencia) | admin@petsalud.cl | Admin2026! |
| VETERINARIO | vet@petsalud.cl | Vet2026! |
| RECEPCIONISTA | recepcion@petsalud.cl | Recepcion2026! |
| ENCARGADO_INVENTARIO | inventario@petsalud.cl | Inventario2026! |
| CLIENTE (acepta promociones) | ana@mail.cl | Cliente2026! |
| CLIENTE (se opuso a promociones) | pedro@mail.cl | Cliente2026! |

```bash
TOKEN=$(curl -s localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"ana@mail.cl","password":"Cliente2026!"}' | jq -r .token)
curl -s localhost:8080/api -H "Authorization: Bearer $TOKEN" | jq ._links
```

## Seguridad

| Rol | Puede |
|---|---|
| CLIENTE | Sus mascotas, citas, compras, puntos, notificaciones e historial médico de sus mascotas; exportar, rectificar o suprimir sus datos |
| RECEPCIONISTA | Agendar y cancelar citas, registrar ventas para un cliente, ver inventario por sucursal. **No** ve datos médicos |
| VETERINARIO | Su agenda, completar citas, registrar y leer el historial médico |
| ENCARGADO_INVENTARIO | Productos, stock, alertas, pedidos a proveedores, ranking de productos |
| ADMIN | Todo lo anterior, usuarios, reportes, campañas, auditoría de accesos médicos |

- Contraseñas con BCrypt; JWT HS256 con emisor y expiración; respuestas 401/403 en JSON con `WWW-Authenticate`.
- Control por dueño de los datos (un cliente no accede a recursos de otro, aunque adivine el id).
- Integridad de reservas y compras: transacciones, validación de stock antes de descontar (todo o nada) y control
  optimista (`@Version`) en citas e inventario; una modificación simultánea responde **409**.
- Resiliencia: si ms-fidelizacion no responde, la venta o la atención se registran igual y los puntos quedan pendientes
  hasta el reintento automático (referencias `venta-N` / `cita-N`, sin duplicar puntos). El gateway responde 503 con un
  mensaje claro cuando un servicio está caído.
- Ley de datos personales: consentimiento obligatorio al registrarse, acceso y portabilidad (`GET /api/privacidad/mis-datos`),
  rectificación y oposición (`PUT`), supresión por anonimización (`DELETE /api/privacidad/mi-cuenta`), auditoría de cada
  acceso a datos médicos y minimización de datos entre servicios.

## Documentación de la API

- **OpenAPI 3:** cada servicio publica su contrato en `/v3/api-docs`; el gateway los reúne en un solo Swagger UI.
  Copias exportadas y validadas en [`docs/openapi/`](docs/openapi) (77 operaciones).
- **HATEOAS (HAL):** las respuestas incluyen `_links` que dependen del rol y del estado del recurso (por ejemplo, una cita
  `AGENDADA` ofrece `completar` al veterinario y `cancelar` al cliente; un inventario bajo el umbral enlaza a los pedidos
  pendientes). Los enlaces entre servicios apuntan al gateway.
- **Postman:** [`postman/PetSalud-EFT.postman_collection.json`](postman) recorre el sistema de punta a punta
  (57 peticiones, 122 aserciones). Con los servicios en ejecución: `newman run postman/PetSalud-EFT.postman_collection.json`.

## Pruebas y cobertura

```bash
./mvnw clean verify
```

| Módulo | Pruebas | Líneas | Ramas |
|---|---|---|---|
| petsalud-common | 31 | 100 % | 93,9 % |
| ms-usuarios | 53 | 100 % | 94,0 % |
| ms-clinica | 59 | 99,7 % | 93,5 % |
| ms-comercial | 56 | 100 % | 98,4 % |
| ms-fidelizacion | 28 | 100 % | 90,3 % |
| api-gateway | 18 | 100 % | 75,0 % |
| **Total** | **245** | **99,9 %** | **94,3 %** |

- Reporte agregado: `reporte-cobertura/target/site/jacoco-aggregate/index.html`; por módulo: `<módulo>/target/site/jacoco/index.html`.
- La compilación falla si algún módulo baja de 80 % de líneas.
- Tipos de prueba: unitarias con Mockito (servicios y reglas de negocio), capa web con `@WebMvcTest` (seguridad por rol,
  errores y enlaces HATEOAS), clientes REST con `MockRestServiceServer`, consultas JPQL con `@DataJpaTest`, integración
  con H2 (rollback y concurrencia), contrato OpenAPI de cada servicio y enrutamiento del gateway con servidores de prueba.

## Estructura

```
petsalud-backend/
├── api-gateway/          ├── ms-fidelizacion/      ├── docs/openapi/
├── petsalud-common/      ├── reporte-cobertura/    ├── postman/
├── ms-usuarios/          ├── iniciar-todo.sh / .ps1
├── ms-clinica/           ├── detener-todo.sh
└── ms-comercial/         └── pom.xml (proyecto Maven multimódulo)
```
