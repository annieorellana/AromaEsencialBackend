# Contrato de la API (acuerdo entre las 4 partes)

Base: `http://localhost:8080/api/v1` · Formato: JSON · Errores: siempre `ApiError`
(`timestamp`, `status`, `error`, `mensaje`, `ruta`, `detalles[]`).

Las rutas están definidas en `config/ApiPaths.java`. Este contrato permite que el frontend avance sin esperar al backend de otra parte.

## Autenticación
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/auth/login` | público | Entrega `{ token, tipo: "Bearer", id, nombre, correo, rol }` y cookie `refreshToken` HttpOnly |
| POST | `/auth/registro` | público | Crea un CLIENTE |
| POST | `/auth/refresh` | público con cookie | Rota la cookie y entrega `{ token, tipo }`; valida origen |
| POST | `/auth/logout` | público con cookie | Revoca la cookie y responde 204 |
| GET/POST/PUT/DELETE | `/usuarios`, `/usuarios/{id}` | ADMINISTRADOR | CRUD de usuarios |

El JWT se envía en cada petición protegida: `Authorization: Bearer <token>`.
La cookie de renovación se envía automáticamente por el navegador (`credentials: 'include'`).
Una cookie ya usada en `/auth/refresh` queda revocada: reutilizarla responde 401.
Un origen externo es bloqueado por CORS (403) y, si no hay `Origin`, por la validación del controlador (403 ApiError).

### Reglas de validación del registro y de usuarios
- RUN chileno de 7 u 8 dígitos con dígito verificador calculado por módulo 11 (acepta puntos y guion).
- Correo: solo `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`.
- Contraseña: 8 a 72 caracteres; se guarda como hash BCrypt y nunca se devuelve.

Errores de autenticación y autorización (todos con formato `ApiError`):

| Situación | Código |
|---|---|
| Sin token / token inválido / credenciales incorrectas / cookie reutilizada | 401 |
| Rol sin permiso / origen no permitido | 403 |
| Correo o RUN duplicados | 409 |

## Categorías — Parte 2
| Método | Ruta | Acceso |
|---|---|---|
| GET | `/categorias`, `/categorias/{id}` | público |
| POST / PUT / DELETE | `/categorias`, `/categorias/{id}` | ADMINISTRADOR |

## Productos — Parte 2
| Método | Ruta | Acceso |
|---|---|---|
| GET | `/productos` (filtros opcionales `?categoriaId=`, `?buscar=`) | público (VENDEDOR también) |
| GET | `/productos/{id}`, `/productos/ofertas` | público |
| GET | `/productos/stock-critico` | ADMINISTRADOR |
| POST / PUT / DELETE | `/productos`, `/productos/{id}` | ADMINISTRADOR |

### Ejemplos del catálogo (ya implementado)

`POST /api/v1/productos` — cuerpo:
```json
{
  "codigo": "PF-020",
  "nombre": "Ocean Breeze",
  "descripcion": "Notas marinas y cítricas.",
  "precio": 59000,
  "stock": 15,
  "stockCritico": 5,
  "imagen": "https://ejemplo.cl/ocean.jpg",
  "oferta": false,
  "categoriaId": 1
}
```
Respuesta `201 Created`:
```json
{
  "id": 17, "codigo": "PF-020", "nombre": "Ocean Breeze", "descripcion": "Notas marinas y cítricas.",
  "precio": 59000, "stock": 15, "stockCritico": 5, "enStockCritico": false,
  "imagen": "https://ejemplo.cl/ocean.jpg", "oferta": false,
  "categoriaId": 1, "categoriaNombre": "Hombre"
}
```
`POST /api/v1/categorias` — cuerpo: `{ "nombre": "Infantil", "descripcion": "Fragancias suaves" }`

Errores (siempre el mismo formato):
```json
{
  "timestamp": "2026-11-08T12:40:00", "status": 400, "error": "Bad Request",
  "mensaje": "Los datos enviados no son válidos.", "ruta": "/api/v1/productos",
  "detalles": ["precio: El precio debe ser mayor a 0"]
}
```
| Situación | Código |
|---|---|
| Datos inválidos | 400 |
| Producto / categoría no existe | 404 |
| Código o nombre duplicado; eliminar categoría con productos o producto ya vendido | 409 |

## Boletas — Parte 3
| Método | Ruta | Acceso |
|---|---|---|
| POST | `/boletas` | CLIENTE (y ADMINISTRADOR) |
| GET | `/boletas` | ADMINISTRADOR y VENDEDOR: todas · CLIENTE: solo las suyas |
| GET | `/boletas/{id}` | igual que arriba |
| PATCH | `/boletas/{id}/estado` | ADMINISTRADOR |

La fila del producto se bloquea con `PESSIMISTIC_WRITE` mientras se descuenta stock al crear una
boleta y mientras se devuelve stock al cancelarla, para evitar ventas dobles concurrentes.

## Verificación (ya implementado)
| Método | Ruta | Acceso |
|---|---|---|
| GET | `/estado` | público |

## Matriz de permisos por rol

| Recurso | ADMINISTRADOR | VENDEDOR | CLIENTE |
|---|:-:|:-:|:-:|
| Tienda (ver productos, comprar) | ✔ | ✔ | ✔ |
| Productos: listar y ver detalle (panel) | ✔ | ✔ | — |
| Productos: crear / editar / eliminar | ✔ | — | — |
| Órdenes: listar y ver detalle | ✔ | ✔ | solo las propias |
| Órdenes: cambiar estado | ✔ | — | — |
| Usuarios, reportes, stock crítico | ✔ | — | — |

> Cualquier cambio en este contrato se avisa al grupo y se actualiza este archivo en el mismo commit.
