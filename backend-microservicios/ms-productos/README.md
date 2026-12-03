# Microservicio 2 — Catálogo de Productos e Inventario

Microservicio propio del proyecto **MultiTienda BexAI** (EFT `DSY1105`), desarrollado en **Spring Boot + Java 17** con **base de datos H2 persistente en archivo**.

- **Puerto:** `8082`
- **URL base:** `http://localhost:8082/api/productos`
- **Persistencia:** H2 en archivo (`./data/productos`), sobrevive al reinicio del PC.
- **Tabla:** `productos` (la crea Hibernate automáticamente desde la entidad JPA).

---

## Requisitos

- **JDK 17 o superior** (el proyecto compila con `java.version=17`).
- **No necesitas instalar Maven**: el proyecto incluye el Maven Wrapper (`mvnw`).

---

## Cómo ejecutar

Desde la carpeta `backend-microservicios/ms-productos`:

```powershell
# Windows
.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
./mvnw spring-boot:run
```

Cuando aparezca `Tomcat started on port 8082`, el servicio está listo.

> **Consola H2:** <http://localhost:8082/h2-console>
> JDBC URL: `jdbc:h2:file:./data/productos` · Usuario: `sa` · Contraseña: (vacía)

---

## Endpoints CRUD

| Método | Ruta | Descripción | Body |
|---|---|---|---|
| `GET` | `/api/productos` | Listar catálogo completo | — |
| `GET` | `/api/productos/codigo/{ean}` | Buscar por código de barras | — |
| `GET` | `/api/productos/{id}` | Obtener producto por id | — |
| `POST` | `/api/productos` | Crear producto | JSON producto |
| `PUT` | `/api/productos/{id}` | Editar producto | JSON producto |
| `PATCH` | `/api/productos/{id}/stock` | Actualizar stock | `{ "stock": 42 }` |
| `DELETE` | `/api/productos/{id}` | Eliminar producto | — |

### Modelo `Producto`

```json
{
  "id": 1,
  "codigoBarras": "7801234567890",
  "nombre": "Leche Entera 1L",
  "categoria": "Lácteos",
  "precio": 1290.0,
  "stock": 24,
  "stockMinimo": 10
}
```

### Ejemplos rápidos (PowerShell)

```powershell
# Listar
Invoke-RestMethod http://localhost:8082/api/productos

# Buscar por código de barras
Invoke-RestMethod http://localhost:8082/api/productos/codigo/7801234567890

# Crear
Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/productos `
  -ContentType "application/json" `
  -Body '{"codigoBarras":"7800000000017","nombre":"Producto Nuevo","categoria":"General","precio":1990.0,"stock":10,"stockMinimo":3}'

# Actualizar stock
Invoke-RestMethod -Method Patch -Uri http://localhost:8082/api/productos/1/stock `
  -ContentType "application/json" -Body '{"stock":50}'

# Eliminar
Invoke-RestMethod -Method Delete -Uri http://localhost:8082/api/productos/1
```

---

## Conexión desde la app Android

En el emulador de Android Studio, `localhost` es el propio teléfono. Para llegar al PC donde corre el microservicio se usa:

```
http://10.0.2.2:8082/
```

En un teléfono físico conectado por cable USB, ejecuta `backend-microservicios/iniciar-microservicios.bat` (configura `adb reverse` automático para `http://127.0.0.1:8082/`). Alternativamente, por Wi-Fi usa la IP local del PC (por ejemplo `http://192.168.1.50:8082/`).

> La app funciona **offline-first**: si este microservicio no está levantado, Retrofit falla de forma controlada y la app sigue operando contra Room.

---

## Datos de prueba

Al primer arranque, si la tabla `productos` está vacía, se cargan los mismos 6 productos de ejemplo que usa la app Android (`DataSeeder.java`).
