# Guía de presentación — conexión Backend ↔ Frontend

Objetivo: levantar la demo en el orden correcto y dejar el frontend hablando con `http://localhost:8080/api/v1` sin errores de CORS, puerto o base de datos.

---

## 1. Orden exacto de arranque

### Paso 1 — MySQL 8.0

1. Verificar que MySQL esté escuchando en `localhost:3306`:

   ```powershell
   Get-NetTCPConnection -State Listen -LocalPort 3306
   # o, si tienes el cliente:
   mysql -u root -p -e "SELECT VERSION();"
   ```

2. La base `aromaesencial` se crea sola (`createDatabaseIfNotExist=true`). No hace falta crearla a mano.

3. Si usas otra contraseña, tengámosla a mano para el siguiente paso. **No la escribas en archivos versionados.**

### Paso 2 — Variables de entorno y backend en el puerto 8080

Desde `_repos/AromaEsencialBackend`, en la misma terminal PowerShell:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/aromaesencial?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago"
$env:DB_USER = "root"
$env:DB_PASSWORD = "TU_CLAVE_MYSQL"
$env:JWT_SECRET = "cambiar-por-una-cadena-aleatoria-de-al-menos-32-caracteres"
.\mvnw.cmd spring-boot:run
```

> `JWT_SECRET` es obligatorio: sin él la aplicación no arranca. Debe tener al menos 32 caracteres.
>
> `.env.example` es solo plantilla: **Spring Boot no carga `.env` automáticamente**. Exporta las variables en la terminal o configúralas en el IDE antes de dar Run.

Verificación:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/estado
```

Respuesta esperada: `estado: OK`, `servicio: AromaEsencial API`, `version: v1`.

Documentación interactiva: <http://localhost:8080/swagger-ui.html>  
JSON OpenAPI: <http://localhost:8080/v3/api-docs>

**Plan B sin MySQL** (solo si falla la base; los datos se reinician al detener el proceso):

```powershell
$env:JWT_SECRET = "cambiar-por-una-cadena-aleatoria-de-al-menos-32-caracteres"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

### Paso 3 — Frontend React

Desde `_repos/AromaEsencialReact`:

```powershell
type .env
# Debe contener exactamente:
# REACT_APP_API_URL=http://localhost:8080/api/v1

npm start
```

- Si no existe `.env`, copia `.env.example` como `.env` y reinicia `npm start`.
- Si quieres usar otro puerto (por ejemplo 3002), ejecuta `$env:PORT=3002; npm start`. Ese puerto ya está autorizado en CORS.
- El frontend abre por defecto en <http://localhost:3000>.

---

## 2. Cómo confirmar que el frontend apunta al backend correcto

1. En la raíz del frontend:

   ```powershell
   type .env
   ```

   Valor esperado: `REACT_APP_API_URL=http://localhost:8080/api/v1`.

2. Si el archivo no existe, se usa el valor por defecto de `src/api/config.js`:

   ```js
   process.env.REACT_APP_API_URL || 'http://localhost:8080/api/v1'
   ```

3. En Chrome → DevTools → **Network**, al iniciar sesión debe aparecer:

   ```text
   POST http://localhost:8080/api/v1/auth/login        200
   GET  http://localhost:8080/api/v1/productos/...     200
   ```

4. `src/api/httpClient.js` inyecta automáticamente la cabecera:

   ```http
   Authorization: Bearer <JWT>
   ```

   y renueva el token con `POST /api/v1/auth/refresh` si recibe un 401. Si cambias `.env`, **reinicia `npm start`**: la variable se lee al compilar.

---

## 3. Usuarios y flujo en vivo

### Credenciales exactas del `DataSeeder`

| Usuario | Correo | Contraseña | Rol | Id |
|---|---|---|---|---|
| Administrador | `admin@duoc.cl` | `admin123` | `ADMINISTRADOR` | 1 |
| Vendedor | `vendedor@duoc.cl` | `vendedor123` | `VENDEDOR` | 2 |
| Cliente | `cliente@duoc.cl` | `cliente123` | `CLIENTE` | 3 |

El seed crea **3 categorías** (Hombre, Mujer, Unisex) y **16 productos** cuando las tablas están vacías.

### Secuencia recomendada para la defensa

1. **Público, sin login**
   - `GET /api/v1/estado` → comprobación de salud, 200.
   - `GET /api/v1/productos` → 16 productos.
   - `GET /api/v1/categorias` → 3 categorías.
   - `GET /api/v1/productos/ofertas` → productos en oferta.

2. **Cliente: login y compra real**
   - `POST /api/v1/auth/login` con `cliente@duoc.cl / cliente123` → copiar el `token`.
   - `POST /api/v1/boletas` con `Authorization: Bearer <token>` y este cuerpo (elige un `productoId` con stock > 1 del listado; aquí se usa el id 2):

     ```json
     {
       "usuarioId": 3,
       "items": [{ "productoId": 2, "cantidad": 1 }],
       "cupon": null,
       "metodoPago": "Tarjeta",
       "metodoEnvio": "retiro",
       "direccionEnvio": null,
       "region": null,
       "comuna": null,
       "telefono": null
     }
     ```

   - Resultado esperado: **201 Created** con el id de la boleta.
   - `GET /api/v1/boletas/{id}` con el mismo token → **200** (el backend valida que la boleta pertenezca al cliente).

3. **Vendedor: solo consultas**
   - Login: `vendedor@duoc.cl / vendedor123`.
   - `GET /api/v1/boletas` y `GET /api/v1/boletas/{id}` → **200**.
   - Intentar `POST /api/v1/productos` → **403** (demuestra el control por rol).

4. **Administrador: gestión y reportes**
   - Login: `admin@duoc.cl / admin123`.
   - `GET /api/v1/productos/stock-critico` → **200**.
   - `GET /api/v1/usuarios` → **200** (nunca devuelve contraseñas).
   - Crear/editar producto o categoría con `POST`/`PUT` → **201/200**.
   - `PATCH /api/v1/boletas/{id}/estado` con `{"estado":"EN_PREPARACION"}` → **200**.
   - En el frontend: **Dashboard** y **Reportes** muestran las mismas ventas y número de órdenes (las canceladas no cuentan en ventas/ticket/productos más vendidos).

5. **Errores para mostrar control**
   - Sin token → `GET /api/v1/productos/stock-critico` → **401**.
   - Con token de cliente → misma ruta → **403**.
   - `GET /api/v1/productos/999999` → **404**.
   - `POST /api/v1/productos` con `nombre: ""` y `precio: 0` → **400**.

---

## 4. Soluciones rápidas

### CORS bloqueado en la consola del navegador

Síntoma: `Access-Control-Allow-Origin` / `CORS policy: No 'Access-Control-Allow-Origin' header`.

1. Confirmar el puerto real del frontend (3000, 3001, 3002 o 5173).
2. El backend permite esos cuatro por defecto en `application.properties`:

   ```properties
   app.cors.allowed-origins=${CORS_ORIGINS:http://localhost:3000,http://localhost:3001,http://localhost:3002,http://localhost:5173}
   ```

3. Si usas otro puerto, exportar y **reiniciar el backend**:

   ```powershell
   $env:CORS_ORIGINS = "http://localhost:3000,http://localhost:4000"
   .\mvnw.cmd spring-boot:run
   ```

4. No usar `*` junto con `allowCredentials=true`. Los métodos y headers ya permitidos son `GET, POST, PUT, PATCH, DELETE, OPTIONS` y `Authorization, Content-Type, Accept`.

### Puerto 8080 ocupado

```powershell
Get-NetTCPConnection -State Listen -LocalPort 8080 | Select-Object LocalPort,OwningProcess
Get-CimInstance Win32_Process -Filter "ProcessId=<PID>" | Select-Object Name,CommandLine
Stop-Process -Id <PID> -Force
```

Si prefieres cambiar el puerto del backend:

```powershell
$env:SERVER_PORT = "8081"
.\mvnw.cmd spring-boot:run
```

Entonces actualiza el frontend y reinicia `npm start`:

```powershell
# .env
REACT_APP_API_URL=http://localhost:8081/api/v1
```

(El CORS no cambia: depende del puerto del **frontend**, no del backend.)

### Conexión a MySQL fallida en plena defensa

Síntoma: `Communications link failure`, `Access denied for user 'root'` o el backend no arranca.

1. Verificar el servicio y el puerto:

   ```powershell
   Get-Service MySQL* | Select-Object Name,Status
   Get-NetTCPConnection -State Listen -LocalPort 3306
   ```

2. Verificar la contraseña en la variable de sesión:

   ```powershell
   $env:DB_PASSWORD = "TU_CLAVE_REAL"
   ```

3. Verificar `DB_URL` (debe apuntar a `localhost:3306/aromaesencial`).
4. Si la base está corrupta o no hay tiempo: usar el perfil H2 del Plan B. Avisar que los datos se resetean al reiniciar y que el `DataSeeder` vuelve a cargar 3 categorías, 16 productos y 3 usuarios.
5. Si el backend ya estaba levantado al empezar (como en la sesión de QA), no hace falta reiniciarlo: comprueba solo `GET /api/v1/estado`.

### Token expirado o 401 inesperado

- El JWT dura 60 minutos por defecto (`JWT_EXPIRATION_MINUTES`). El frontend renueva con la cookie HttpOnly vía `/auth/refresh`.
- Si estás probando en Swagger con *Authorize*, vuelve a pegar un token nuevo obtenido en `/auth/login`.
- Si el reloj del sistema está desfasado, el token puede parecer vencido: sincroniza la hora.

---

## 5. Checklist rápido antes de mostrar

- [ ] `GET http://localhost:8080/api/v1/estado` → 200.
- [ ] Swagger abre en `http://localhost:8080/swagger-ui.html`.
- [ ] `type .env` del frontend → `REACT_APP_API_URL=http://localhost:8080/api/v1`.
- [ ] Login de los tres roles devuelve token.
- [ ] `GET /productos` devuelve 16 y `GET /categorias` devuelve 3.
- [ ] En DevTools no hay errores CORS ni peticiones a otra URL base.
- [ ] Evidencias disponibles en `docs/evidencias-qa/` (`REPORTE_PRUEBAS.md`, capturas y `resultados_pruebas.json`).
