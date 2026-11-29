# AromaEsencial — Backend (Spring Boot)

Backend REST de la tienda de perfumes **AromaEsencial** · DSY1104 Desarrollo Fullstack II · Evaluación Parcial 3.
Frontend: repositorio `AromaEsencialReact`.

**Stack:** Java 17 · Spring Boot 3.5 · Spring Data JPA · Spring Security + JWT · MySQL 8.0 (H2 solo en pruebas) · Swagger (springdoc) · Maven Wrapper.

## Cómo ejecutarlo

> No hace falta instalar Maven. En Windows usa `.\mvnw.cmd` (en Linux/Mac, `./mvnw`).

### 1. Configurar secretos

Copia `.env.example` como referencia y define **`JWT_SECRET`** (obligatorio, mínimo 32 caracteres).
El backend **no arranca sin esa variable**; no hay secreto por defecto y `.env` está ignorado por Git.

```powershell
$env:JWT_SECRET = "una-cadena-aleatoria-de-al-menos-32-caracteres"
$env:DB_USER = "root"
$env:DB_PASSWORD = "tu_clave"
```

### 2. Base por defecto — MySQL 8.0 (usada en la revalidación y en las capturas)

Con MySQL en el puerto 3306 (la base `aromaesencial` se crea sola):

```powershell
.\mvnw.cmd spring-boot:run
```

También puede usarse `..\iniciar-backend.ps1`, que toma `DB_PASSWORD` del entorno, `CORS_ORIGINS=http://localhost:3000,http://localhost:3001,http://localhost:5173` y `COOKIE_SECURE=false`.

### 3. Perfil H2 — solo para pruebas o arranque sin MySQL

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Este perfil **no se usó** para las capturas ni para la verificación final sobre base real.

Al iniciar, el `DataSeeder` carga 3 categorías, 16 perfumes y un usuario por rol.

| Qué | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| Estado de la API (público) | http://localhost:8080/api/v1/estado |
| Consola H2 (solo perfil h2) | http://localhost:8080/h2-console (`jdbc:h2:mem:aromaesencial`, usuario `sa`) |

**Usuarios de demostración (solo desarrollo):** `admin@duoc.cl / admin123` · `vendedor@duoc.cl / vendedor123` · `cliente@duoc.cl / cliente123`.

### Pruebas

```powershell
.\mvnw.cmd -B clean test
```

Estado verificado: **71 pruebas, 0 fallos, 0 errores** (JUnit 5 + Mockito + MockMvc/H2). Además, la API corriendo sobre MySQL 8.0.46 pasó **21 comprobaciones manuales, 0 fallos**.

## Seguridad y contrato

- `POST /api/v1/auth/login` devuelve `{ token, tipo, id, nombre, correo, rol }` y cookie `refreshToken` HttpOnly.
- `POST /api/v1/auth/refresh` rota esa cookie y entrega un JWT nuevo; requiere un origen permitido.
- `POST /api/v1/auth/logout` revoca la cookie y la elimina del navegador.
- Todas las respuestas de error usan `ApiError`: `timestamp`, `status`, `error`, `mensaje`, `ruta`, `detalles[]`.
- Contraseñas BCrypt; RUN con módulo 11; correos solo `@duoc.cl`, `@profesor.duoc.cl` y `@gmail.com`.
- Stock con bloqueo pesimista (`PESSIMISTIC_WRITE`) al crear o cancelar boletas.
- Matriz de roles y ejemplos JSON en `docs/CONTRATO_API.md`; esquema en `docs/MODELO_DATOS.md`.

## Estructura

```
src/main/java/cl/duoc/aromaesencial
├── config/        ApiPaths, CorsConfig, OpenApiConfig, SecurityConfig, DataSeeder
├── controller/    Estado, Auth, Usuario, Categoria, Producto, Boleta
├── exception/     ApiError, GlobalExceptionHandler, CredencialesInvalidasException, ...
├── model/         Usuario, Boleta, DetalleBoleta, Producto, Categoria, Rol, EstadoBoleta
├── repository/    un JpaRepository por entidad (incluye bloqueo de stock)
├── service/       AuthService, RefreshTokenService, UsuarioService, BoletaService, ...
├── validation/    @RunChileno, @CorreoPermitido, ValidadorChileno
└── security/      JwtService, JwtAuthenticationFilter, SecurityErrorHandler, BoletaSecurityService
```

Los controladores trabajan con DTOs: nunca exponen entidades ni contraseñas.

## Equipo

Participación confirmada y trazabilidad de identidades en `.mailmap` y `docs/DIVISION_EQUIPO.md`:

| Integrante | Responsable principal |
|---|---|
| Anastasia Orellana | Base del backend y README |
| Tamara Gutiérrez | Integración React–Spring del catálogo, CRUD de usuarios y pruebas |
| Martina Aedo | Boletas/órdenes, vista vendedor, dashboard, PRs y merges |
| Natalia Yañez | JWT, seguridad por roles, sesiones y rutas protegidas |

> Equipo de 4 integrantes (autorización del docente pendiente de adjuntar).

## Conexión con el frontend

El cliente React debe enviar `Authorization: Bearer <token>` en las rutas protegidas y usar
`credentials: 'include'` para la cookie de renovación. Base de la API: `http://localhost:8080/api/v1`.
La prueba mínima de integración es `GET /estado`, que es pública.
