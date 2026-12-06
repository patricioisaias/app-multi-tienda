# ms-productos — Catálogo, Categorías, Fotografías e Inventario por Sucursal

Microservicio Spring Boot (Java 17 + JPA + H2) en el puerto **`8082`**.

- **BD local:** `jdbc:h2:file:./data/productos` (`sa` / sin clave) · Consola: `http://localhost:8082/h2-console`
- **Fotografías:** almacenadas en `./uploads/productos` (configurable en `app.uploads.dir`).

## Cómo ejecutar y probar

```powershell
# Ejecutar servicio
.\mvnw.cmd spring-boot:run

# Ejecutar pruebas
.\mvnw.cmd test
```

## Endpoints REST

### Catálogo de productos (`/api/productos`)
| Método | Ruta | Descripción | Autorización (`X-User-Role`) |
| :---: | :--- | :--- | :--- |
| `GET` | `/api/productos` | Lista catálogo general de productos | Todos |
| `GET` | `/api/productos/{id}` | Obtiene producto por ID | Todos |
| `GET` | `/api/productos/codigo/{ean}` | Busca producto por código de barras | Todos |
| `POST` | `/api/productos` | Crea un producto | Admin |
| `PUT` | `/api/productos/{id}` | Edita metadatos/imagen del producto | Admin |
| `PATCH` | `/api/productos/{id}/stock` | Actualiza stock directo | Bodega / Admin |
| `DELETE` | `/api/productos/{id}` | Elimina producto e inventario asociado | Admin |

### Fotografías de productos
| Método | Ruta | Descripción | Autorización |
| :---: | :--- | :--- | :--- |
| `POST` | `/api/productos/imagenes` | Sube fotografía (`multipart/form-data`, campo `archivo`, JPG/PNG/WEBP máx. 5 MB) | Admin |
| `GET` | `/api/productos/imagenes/{nombreArchivo}` | Descarga la fotografía almacenada | Todos |
| `DELETE` | `/api/productos/{id}/imagen` | Elimina la referencia y el archivo local del producto | Admin |

### Inventario independiente por sucursal (`/api/sucursales` y `/api/inventario`)
| Método | Ruta | Descripción | Autorización |
| :---: | :--- | :--- | :--- |
| `GET` | `/api/sucursales` | Lista sucursales oficiales (`Branch`) | Todos |
| `GET` | `/api/inventario` | Lista consolidado global (`BranchInventory`) | Todos |
| `GET` | `/api/inventario/sucursal/{branchId}` | Existencias exclusivas de una sucursal | Todos |
| `GET` | `/api/inventario/producto/{productoId}` | Desglose de existencias de un producto por sucursal | Todos |
| `PUT` | `/api/inventario/sucursal/{branchId}/producto/{productoId}` | Crea/actualiza stock y mínimo solo en esa sucursal | Bodega / Admin |
| `POST` | `/api/inventario/transferencias` | Transfiere unidades entre dos sucursales en forma atómica | Bodega / Admin |

### Categorías (`/api/categorias`)
| Método | Ruta | Descripción | Autorización |
| :---: | :--- | :--- | :--- |
| `GET` | `/api/categorias` | Lista categorías con conteo de productos | Todos |
| `POST` | `/api/categorias` | Crea categoría (valida duplicados) | Admin |
| `PUT` | `/api/categorias/{id}` | Edita categoría y actualiza productos en cascada | Admin |
| `DELETE` | `/api/categorias/{id}?reasignarA={cat}` | Elimina categoría o reasigna productos antes de eliminar | Admin |
