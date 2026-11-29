# Informe de pruebas funcionales — AromaEsencialBackend

**Fecha de ejecución:** 2026-11-29 19:20:50  
**URL base:** `http://localhost:8080`  
**Entorno:** backend ya en ejecución (servidor ya en ejecución (perfil por defecto / MySQL))  
**Resultado global:** **25/25 casos correctos**; Maven `mvnw.cmd test`: **71 pruebas, 0 fallos, 0 errores, 0 omitidas**.

## 1. Alcance e inventario inspeccionado

Se revisaron los 6 controladores (`AuthController`, `EstadoController`, `ProductoController`, `CategoriaController`, `UsuarioController`, `BoletaController`), `SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, `CorsConfig`, `DataSeeder`, `application.properties` y la configuración del frontend React. Total: **26 endpoints** bajo el prefijo común `/api/v1`.

### Endpoints disponibles

| Método | Endpoint | Acceso |
|---|---|---|
| POST | `/api/v1/auth/login` | Público |
| POST | `/api/v1/auth/registro` | Público |
| POST | `/api/v1/auth/refresh` | Público |
| POST | `/api/v1/auth/logout` | Público |
| GET | `/api/v1/estado` | Público |
| GET | `/api/v1/productos` | Público |
| GET | `/api/v1/productos/ofertas` | Público |
| GET | `/api/v1/productos/{id}` | Público |
| GET | `/api/v1/productos/stock-critico` | ADMINISTRADOR |
| POST | `/api/v1/productos` | ADMINISTRADOR |
| PUT | `/api/v1/productos/{id}` | ADMINISTRADOR |
| DELETE | `/api/v1/productos/{id}` | ADMINISTRADOR |
| GET | `/api/v1/categorias` | Público |
| GET | `/api/v1/categorias/{id}` | Público |
| POST | `/api/v1/categorias` | ADMINISTRADOR |
| PUT | `/api/v1/categorias/{id}` | ADMINISTRADOR |
| DELETE | `/api/v1/categorias/{id}` | ADMINISTRADOR |
| GET | `/api/v1/usuarios` | ADMINISTRADOR |
| GET | `/api/v1/usuarios/{id}` | ADMINISTRADOR |
| POST | `/api/v1/usuarios` | ADMINISTRADOR |
| PUT | `/api/v1/usuarios/{id}` | ADMINISTRADOR |
| DELETE | `/api/v1/usuarios/{id}` | ADMINISTRADOR |
| POST | `/api/v1/boletas` | ADMINISTRADOR o CLIENTE |
| GET | `/api/v1/boletas` | ADMINISTRADOR, VENDEDOR o CLIENTE (propias) |
| GET | `/api/v1/boletas/{id}` | ADMINISTRADOR, VENDEDOR o CLIENTE (propias) |
| PATCH | `/api/v1/boletas/{id}/estado` | ADMINISTRADOR |

Documentación interactiva pública: `/swagger-ui.html` y `/v3/api-docs/**`. El `GET /api/v1/estado` también es público. El resto de solicitudes requiere JWT salvo las lecturas del catálogo.

### Seguridad y JWT

- `SecurityConfig` usa sesiones `STATELESS`, CSRF desactivado y `JwtAuthenticationFilter` antes de `UsernamePasswordAuthenticationFilter`.
- `app.jwt.secret` se lee de `JWT_SECRET` (obligatorio, mínimo 32 caracteres); `app.jwt.expiration-minutes` por defecto es 60.
- El token incluye `sub` = correo y claim `rol` = `ADMINISTRADOR`, `VENDEDOR` o `CLIENTE`; se envía como `Authorization: Bearer <token>`.
- Errores 401/403 se devuelven con cuerpo `ApiError` mediante `SecurityErrorHandler`.
- CORS: orígenes por defecto `http://localhost:3000,http://localhost:3001,http://localhost:3002,http://localhost:5173`; métodos `GET, POST, PUT, PATCH, DELETE, OPTIONS`; headers `Authorization, Content-Type, Accept`; `allowCredentials=true`.

### Usuarios de demostración (`DataSeeder`)

| Correo | Contraseña | Rol | Id observado en API |
|---|---|---|---|
| `admin@duoc.cl` | `admin123` | `ADMINISTRADOR` | 1 |
| `vendedor@duoc.cl` | `vendedor123` | `VENDEDOR` | 2 |
| `cliente@duoc.cl` | `cliente123` | `CLIENTE` | 3 |

El seeder carga además **3 categorías** (Hombre, Mujer, Unisex) y **16 productos** desde `src/main/resources/seed/productos.json` cuando las tablas están vacías.

## 2. Tabla de casos de prueba ejecutados

| ID | Endpoint | Método | Rol | Datos enviados | Esperado vs. obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| AUTH-01 | `/api/v1/auth/login` | POST | Público | {"correo":"admin@duoc.cl","password":"admin123"} | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/01_login_jwt.png` |
| AUTH-02 | `/api/v1/auth/login` | POST | Público | {"correo":"vendedor@duoc.cl","password":"vendedor123"} | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| AUTH-03 | `/api/v1/auth/login` | POST | Público | {"correo":"cliente@duoc.cl","password":"cliente123"} | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| AUTH-04 | `/api/v1/auth/login` | POST | Público | {"correo":"admin@duoc.cl","password":"incorrecta"} | 401 vs. **401** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| SEG-01 | `/api/v1/productos/stock-critico` | GET | Anónimo (sin token) | — | 401 vs. **401** | ✅ PASÓ | `docs/evidencias-qa/08_error_401_sin_token.png` |
| SEG-02 | `/api/v1/productos/stock-critico` | GET | CLIENTE | — | 403 vs. **403** | ✅ PASÓ | `docs/evidencias-qa/09_error_403_rol_insuficiente.png` |
| SEG-03 | `/api/v1/productos` | POST | VENDEDOR | {"codigo":"PF-NO","nombre":"No","precio":1,"stock":1,"stockCritico":1,"categoriaId":1} | 403 vs. **403** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| SEG-04 | `/api/v1/usuarios` | GET | CLIENTE | — | 403 vs. **403** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| PUB-01 | `/api/v1/estado` | GET | Público | — | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| PUB-02 | `/api/v1/productos` | GET | Público | — | 200 vs. **200** (Productos devueltos: 16) | ✅ PASÓ | `docs/evidencias-qa/02_listar_productos.png` |
| PUB-03 | `/api/v1/categorias` | GET | Público | — | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/03_listar_categorias.png` |
| ERR-01 | `/api/v1/productos/999999` | GET | Público | — | 404 vs. **404** | ✅ PASÓ | `docs/evidencias-qa/11_error_404_no_encontrado.png` |
| ERR-02 | `/api/v1/productos` | POST | ADMINISTRADOR | {"codigo":"PF-INVALIDO","nombre":"","precio":0,"stock":-1,"stockCritico":null,"categoriaId":null} | 400 vs. **400** | ✅ PASÓ | `docs/evidencias-qa/10_error_400_datos_invalidos.png` |
| CRUD-01 | `/api/v1/categorias` | POST | ADMINISTRADOR | {"nombre":"QA Temporal 45343","descripcion":"Categoría temporal de la batería QA"} | 201 vs. **201** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| CRUD-02 | `/api/v1/productos` | POST | ADMINISTRADOR | {"codigo":"PF-QA-845371","nombre":"Perfume QA Temporal","descripcion":"Creado por la batería de pruebas QA","precio":39990,"stock":8,"stockCritico":2,"imagen":"","oferta":false,"categoriaId":5} | 201 vs. **201** | ✅ PASÓ | `docs/evidencias-qa/04_crear_producto.png` |
| CRUD-03 | `/api/v1/productos/18` | PUT | ADMINISTRADOR | {"codigo":"PF-QA-845371","nombre":"Perfume QA Actualizado","descripcion":"Actualizado por la batería de pruebas QA","precio":42990,"stock":9,"stockCritico":2,"imagen":"","oferta":false,"categoriaId":5} | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/05_actualizar_producto.png` |
| CRUD-04 | `/api/v1/productos/18` | GET | Público | — | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| COMP-01 | `/api/v1/boletas` | POST | CLIENTE | {"usuarioId":3,"items":[{"productoId":1,"cantidad":1}],"cupon":null,"metodoPago":"Tarjeta","metodoEnvio":"retiro","direccionEnvio":null,"region":null,"comuna":null,"telefono":null} | 201 vs. **201** | ✅ PASÓ | `docs/evidencias-qa/06_crear_boleta.png` |
| COMP-02 | `/api/v1/boletas/2` | GET | CLIENTE | — | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| COMP-03 | `/api/v1/boletas/2/estado` | PATCH | ADMINISTRADOR | {"estado":"EN_PREPARACION"} | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| SEG-05 | `/api/v1/boletas/2/estado` | PATCH | CLIENTE | {"estado":"ENTREGADA"} | 403 vs. **403** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| COMP-04 | `/api/v1/boletas` | GET | ADMINISTRADOR | — | 200 vs. **200** | ✅ PASÓ | `docs/evidencias-qa/07_listar_boletas.png` |
| ERR-03 | `/api/v1/boletas` | POST | CLIENTE | {"usuarioId":3,"items":[{"productoId":999999,"cantidad":1}],"cupon":null,"metodoPago":"Tarjeta","metodoEnvio":"retiro"} | 400/404 vs. **404** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| LIM-01 | `/api/v1/productos/18` | DELETE | ADMINISTRADOR | — | 204 vs. **204** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |
| LIM-02 | `/api/v1/categorias/5` | DELETE | ADMINISTRADOR | — | 204 vs. **204** | ✅ PASÓ | `docs/evidencias-qa/resultados_pruebas.json` |

Cobertura por caso: **AUTH-01** Login administrador; devuelve JWT Bearer; **AUTH-02** Login vendedor; devuelve JWT Bearer; **AUTH-03** Login cliente; devuelve JWT Bearer; **AUTH-04** Login con contraseña incorrecta; **SEG-01** Ruta de administrador sin token; **SEG-02** Ruta de administrador con token de cliente; **SEG-03** Creación de producto con rol vendedor; **SEG-04** Listado de usuarios con rol cliente; **PUB-01** Health check de la API; **PUB-02** Catálogo público (16 productos del seed); **PUB-03** Categorías públicas (3 del seed); **ERR-01** Producto inexistente; **ERR-02** Producto con campos obligatorios inválidos; **CRUD-01** Crear categoría temporal; **CRUD-02** Crear producto temporal; **CRUD-03** Actualizar producto temporal; **CRUD-04** Consultar producto creado; **COMP-01** Crear boleta real con cliente demo; **COMP-02** Consultar boleta creada como cliente; **COMP-03** Cambiar estado de boleta a EN_PREPARACION; **SEG-05** Cliente intenta cambiar estado de boleta; **COMP-04** Listar boletas como administrador; **ERR-03** Boleta con producto inexistente; **LIM-01** Eliminar producto temporal de prueba; **LIM-02** Eliminar categoría temporal de prueba.

## 3. Evidencias capturadas

Las capturas se tomaron con Chrome headless + CDP desde el mismo origen del backend (`http://localhost:8080`, dentro de Swagger UI), ejecutando `fetch` real. Cada imagen muestra método, ruta, rol, datos enviados, código esperado, código obtenido y cuerpo JSON real. Todas pasaron verificación OCR de pistas clave.

| Archivo | Contenido principal |
|---|---|
| `docs/evidencias-qa/00_swagger_ui.png` | Swagger UI / OpenAPI de la API |
| `docs/evidencias-qa/01_login_jwt.png` | POST /auth/login con JWT devuelto (AUTH-01) |
| `docs/evidencias-qa/02_listar_productos.png` | GET /productos, 16 productos (PUB-02) |
| `docs/evidencias-qa/03_listar_categorias.png` | GET /categorias (PUB-03) |
| `docs/evidencias-qa/04_crear_producto.png` | POST /productos → 201 (CRUD-02) |
| `docs/evidencias-qa/05_actualizar_producto.png` | PUT /productos/{id} → 200 (CRUD-03) |
| `docs/evidencias-qa/06_crear_boleta.png` | POST /boletas → 201 (COMP-01) |
| `docs/evidencias-qa/07_listar_boletas.png` | GET /boletas → 200 (COMP-04) |
| `docs/evidencias-qa/08_error_401_sin_token.png` | GET /stock-critico sin token → 401 (SEG-01) |
| `docs/evidencias-qa/09_error_403_rol_insuficiente.png` | GET /stock-critico con rol cliente → 403 (SEG-02) |
| `docs/evidencias-qa/10_error_400_datos_invalidos.png` | POST /productos inválido → 400 (ERR-02) |
| `docs/evidencias-qa/11_error_404_no_encontrado.png` | GET /productos/999999 → 404 (ERR-01) |
| `docs/evidencias-qa/12_openapi_json.png` | Documento OpenAPI JSON en `/v3/api-docs` |
| `docs/evidencias-qa/resultados_pruebas.json` | Respuestas crudas de los 25 casos con tiempos |

## 4. Resultado y limpieza

- **Batería funcional:** 25/25 casos correctos contra el servidor real en `http://localhost:8080`.
- **Maven:** `./mvnw.cmd test` → `BUILD SUCCESS`, 71 pruebas, 0 fallos, 0 errores, 0 omitidas (JUnit 5 + Mockito + MockMvc/H2: base inicial, auth, boletas, catálogo, seguridad, JWT y servicios).
- **Limpieza:** los recursos temporales CRUD-01/02/03/04 y LIM-01/02 se crearon y eliminaron en la misma batería. El catálogo quedó en **16 productos y 3 categorías**, sin productos `QA`.
- **Dato persistente:** la boleta creada en COMP-01 permanece en la base para demostrar el flujo de negocio; su estado se dejó en `EN_PREPARACION`.
- **No verificado:** arranque desde cero con MySQL propio (se usó el proceso Java ya levantado) y revisión visual humana de las capturas (la validación fue funcional/OCR).
