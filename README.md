# Backend Clínica Veterinaria PetSalud

Backend REST (Spring Boot 3.3 · Java 17+) para la Clínica Veterinaria **PetSalud**, con
**autenticación por usuario y contraseña**, **autorización por rol** (`CLIENTE`, `VETERINARIO`, `ADMIN`)
y una suite de **164 pruebas unitarias** (JUnit 5 + Mockito + Spring Security Test) con reportes HTML/XML y cobertura JaCoCo.

> Actividad sumativa — Desarrollo Backend II (PBY2202), semana 6:
> *Aplicando mecanismos de autenticación en microservicios y validando su implementación con pruebas unitarias.*

## Resultados

| Indicador | Valor |
|---|---|
| Pruebas ejecutadas | **164** — 0 fallos, 0 errores, 0 omitidas |
| Cobertura de líneas (JaCoCo) | **100 %** (478/478) |
| Cobertura de instrucciones | **100 %** (2.309/2.309) |
| Cobertura de ramas | **95,6 %** (151/158) |
| Umbral exigido por la build (`jacoco:check`) | ≥ 80 % de líneas |

Evidencias (capturas y logs) en [`docs/evidencias/`](docs/evidencias/).

## Requisitos

- JDK 17 o superior (probado con JDK 24)
- No requiere Maven instalado: se usa el wrapper `./mvnw`
- MySQL 8 solo para ejecutar la aplicación (las pruebas usan H2 en memoria)

## Ejecutar las pruebas

```bash
./mvnw clean verify      # pruebas + reportes + verificación de cobertura mínima
./mvnw test              # solo pruebas y reportes
./mvnw test -Dtest=VentaServiceImplTest   # una clase específica
```

| Reporte | Ubicación |
|---|---|
| Resultados HTML (Surefire) | `target/reports/surefire.html` |
| Resultados XML/TXT (Surefire) | `target/surefire-reports/` |
| Cobertura HTML (JaCoCo) | `target/site/jacoco/index.html` |
| Cobertura XML/CSV (JaCoCo) | `target/site/jacoco/jacoco.xml`, `jacoco.csv` |

## Ejecutar la aplicación

```bash
export DB_USERNAME=root DB_PASSWORD=******
export ADMIN_EMAIL=admin@petsalud.cl ADMIN_PASSWORD=CambiarEsto123   # crea el primer ADMIN si la BD está vacía
./mvnw spring-boot:run
```

Ejemplos (HTTP Basic):

```bash
# Registro público (siempre queda como CLIENTE)
curl -X POST localhost:8080/api/usuarios/registro -H 'Content-Type: application/json' \
     -d '{"email":"ana@mail.cl","password":"ClaveSegura1","nombre":"Ana"}'

# Verificar credenciales y rol
curl -u ana@mail.cl:ClaveSegura1 localhost:8080/api/auth/me
```

## Estructura

```
src/main/java/com/petsalud/backendpetsalud
├── controller/   Endpoints REST (+ AuthController /api/auth/me)
├── entity/       Entidades JPA con reglas de dominio (Cita, EstadoCita, Mascota, Venta, Producto…)
├── exception/    RecursoNoEncontradoException + GlobalExceptionHandler (400/403/404/409)
├── repository/   Spring Data JPA
├── security/     SecurityConfig, UsuarioDetailsService, ControlAccesoPropietario, AdminInicial
└── service/      Lógica de negocio
src/test/java/com/petsalud/backendpetsalud
├── entity/       Pruebas de dominio puras (JUnit 5)
├── service/      Pruebas de servicios con Mockito
├── security/     Pruebas de componentes de seguridad
├── controller/   Pruebas de autenticación y autorización por rol (@WebMvcTest + MockMvc)
└── repository/   Consultas JPA sobre H2 (@DataJpaTest)
```

## Matriz de autorización

| Recurso | Anónimo | CLIENTE | VETERINARIO | ADMIN |
|---|:-:|:-:|:-:|:-:|
| `POST /api/usuarios/registro` | ✅ | ✅ | ✅ | ✅ |
| `/api/usuarios/**` (gestión) | 401 | 403 | 403 | ✅ |
| `POST /api/citas` (agendar) | 401 | ✅ | 403 | ✅ |
| `PUT /api/citas/{id}/estado` | 401 | 403 | ✅ | ✅ |
| `GET /api/citas/veterinario/**`, `/entre-fechas` | 401 | 403 | ✅ | ✅ |
| `GET/POST /api/expedientes/**` | 401 | 403 | ✅ | ✅ |
| `DELETE /api/expedientes/**` | 401 | 403 | 403 | ✅ |
| `POST/PUT /api/mascotas/**` | 401 | ✅ (solo propias) | 403 | ✅ |
| `DELETE /api/mascotas/**` | 401 | 403 | 403 | ✅ |
| `GET /api/productos/**` | 401 | ✅ | ✅ | ✅ |
| `POST/PUT/DELETE /api/productos`, `GET /stock-bajo` | 401 | 403 | 403 | ✅ |
| `POST /api/ventas` | 401 | ✅ (solo propias) | 403 | ✅ |
| `GET /api/ventas` (todas) | 401 | 403 | 403 | ✅ |
| `POST/DELETE /api/notificaciones/**`, `/api/recompensas/**` | 401 | 403 | 403 | ✅ |
| `GET …/usuario/{id}` (ventas, mascotas, notificaciones, recompensas) | 401 | solo su id | ✅ | ✅ |

## Principales correcciones respecto al código base

| # | Problema detectado | Corrección |
|---|---|---|
| 1 | El proyecto no compilaba (`application.properties` en ISO-8859-1) | Archivo en UTF-8 y credenciales por variables de entorno |
| 2 | CSRF activo en API stateless: todo POST/PUT/DELETE respondía 403 | CSRF deshabilitado (autenticación por cabecera, sin cookies) |
| 3 | Reglas por rol solo para rutas inexistentes (`/api/admin/**`) | Matriz de autorización por recurso y método HTTP |
| 4 | Contraseñas guardadas en texto plano → el login BCrypt nunca funcionaba | `PasswordEncoder` en el registro |
| 5 | Registro público permitía auto-asignarse ADMIN | Registro fuerza `CLIENTE`; alta de roles solo por ADMIN |
| 6 | La contraseña se devolvía en el JSON | `@JsonProperty(WRITE_ONLY)` |
| 7 | Un cliente podía ver datos de otro (IDOR) | `ControlAccesoPropietario` |
| 8 | Recursión infinita en `toString`/JSON (Lombok `@Data` bidireccional) | `@ToString.Exclude`, `@JsonIgnore` |
| 9 | `cancelarCita` eliminaba el registro | Cambia el estado a `CANCELADA` (enum `EstadoCita` con transiciones válidas) |
| 10 | Sin control de horarios del veterinario | Validación de conflicto de horario (HTTP 409) |
| 11 | Venta descontaba stock parcialmente si fallaba; no permitía 2 unidades del mismo producto | Validación previa + `@Transactional`; cantidades por producto |
| 12 | Excepciones de negocio → HTTP 500 | `GlobalExceptionHandler` (400/403/404/409) |
| 13 | JDK 23+ no ejecuta Lombok automáticamente | `annotationProcessorPaths` en `maven-compiler-plugin` |

## Integrantes

- Enrique Tello Mancilla
- _(completar integrantes del grupo)_
