# Backend de Microservicios — MultiTienda BexAI

Conjunto de **3 microservicios Spring Boot (Java 17 + JPA + H2)** consumidos por la app Android mediante Retrofit en modo *Offline-First*. En local persisten en archivo H2 y en el perfil `render` operan en memoria dentro de Docker.

---

## Servicios y puertos

| Carpeta | Puerto | Build | Endpoints principales | Consola H2 (local) |
| :--- | :---: | :---: | :--- | :--- |
| **[`ms-usuarios`](ms-usuarios/README.md)** | `8081` | Gradle | `/api/usuarios` (login, registro, perfil, soft delete, recuperar clave) y `/api/tiendas` | `http://localhost:8081/h2-console` |
| **[`ms-productos`](ms-productos/README.md)** | `8082` | Maven | `/api/productos`, `/api/productos/imagenes`, `/api/categorias`, `/api/sucursales`, `/api/inventario` y `/api/inventario/transferencias` | `http://localhost:8082/h2-console` |
| **[`ms-movimientos`](ms-movimientos/README.md)** | `8083` | Gradle | `/api/movimientos` (historial, auditoría y aprobación de solicitudes) y `/api/alertas/quiebres` | `http://localhost:8083/h2-console` |

---

## Ejecución rápida (Windows)

```powershell
# Levanta los 3 servicios y configura adb reverse si hay celular USB
.\iniciar-microservicios.bat
```

## Ejecución individual

```powershell
# MS-1: Usuarios y Tiendas (8081)
cd ms-usuarios; .\gradlew.bat bootRun

# MS-2: Productos e Inventario por Sucursal (8082)
cd ms-productos; .\mvnw.cmd spring-boot:run

# MS-3: Movimientos y Alertas (8083)
cd ms-movimientos; .\gradlew.bat bootRun
```

## Despliegue en Render

Cada servicio incluye su `Dockerfile` multi-stage y perfil `render`, orquestados en [`render.yaml`](../render.yaml). Consulta [`docs/RENDER_DESPLIEGUE.md`](../docs/RENDER_DESPLIEGUE.md) para el paso a paso.
