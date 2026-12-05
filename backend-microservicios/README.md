# Backend de Microservicios — MultiTienda BexAI (`DSY1105`)

Esta carpeta contiene los **3 microservicios Spring Boot** desarrollados por el equipo, cada uno con su propia base de datos relacional **H2 persistente en disco en local** (y **H2 en memoria** en el perfil `render`) y sus endpoints REST JSON para consumo desde la app Android mediante **Retrofit**.

---

## Arquitectura de los 3 Microservicios

| Carpeta | Responsable | Puerto | Motor Build | Base de Datos H2 | Endpoints Principales |
| :--- | :--- | :---: | :---: | :--- | :--- |
| **`ms-usuarios`** | Patricio Céspedes | `8081` | Gradle (`gradlew.bat`) | `./data/usuariosdb` | `/api/usuarios` (login, registro, recuperar, perfil) y `/api/tiendas` |
| **`ms-productos`** | Daniel Aedo | `8082` | Maven (`mvnw.cmd`) | `./data/productos` | `/api/productos` (CRUD completo, búsqueda EAN, `PATCH /stock`) |
| **`ms-movimientos`** | Angelo Ponce | `8083` | Gradle (`gradlew.bat`) | `./data/movimientosdb` | `/api/movimientos` (historial, registro) y `/api/alertas/quiebres` |

---

## Despliegue en Render (Docker + H2 en memoria)

Cada microservicio incluye un `Dockerfile` multi-stage listo para Render:

| Servicio | Root Directory | Perfil | Endpoint de salud |
| :--- | :--- | :--- | :--- |
| `multitienda-usuarios` | `backend-microservicios/ms-usuarios` | `render` | `/api/usuarios` |
| `multitienda-productos` | `backend-microservicios/ms-productos` | `render` | `/api/productos` |
| `multitienda-movimientos` | `backend-microservicios/ms-movimientos` | `render` | `/api/movimientos` |

* Render inyecta la variable `PORT`; no se debe fijar manualmente.
* El perfil `render` usa H2 **en memoria** y vuelve a sembrar los datos al arrancar.
* En local se mantiene H2 persistente en archivo.
* El blueprint [`render.yaml`](../render.yaml) permite crear los 3 servicios de una vez.
* Guía completa: [`docs/RENDER_DESPLIEGUE.md`](../docs/RENDER_DESPLIEGUE.md).

---


## Cómo Levantar los 3 Microservicios en 1 Clic

### Opción 1: Doble clic en Windows (Recomendada para la Defensa)
Haz doble clic sobre el archivo **`iniciar-microservicios.bat`** dentro de esta carpeta (o ejecuta `.\iniciar-microservicios.ps1` desde PowerShell).

El script hace todo automáticamente:
1. Detecta `JAVA_HOME` (o usa el JDK embebido de Android Studio si no está configurado en el PC del laboratorio).
2. Abre 3 consolas tituladas levantando `ms-usuarios` (`8081`), `ms-productos` (`8082`) y `ms-movimientos` (`8083`).
3. Si hay un **celular físico conectado por USB**, ejecuta automáticamente **`adb reverse`** para los puertos `8081`, `8082` y `8083`.

### Opción 2: Levantar un microservicio individual
```powershell
# MS-1: Usuarios y Tiendas (8081)
cd backend-microservicios/ms-usuarios
.\gradlew.bat bootRun

# MS-2: Productos (8082)
cd backend-microservicios/ms-productos
.\mvnw.cmd spring-boot:run

# MS-3: Movimientos y Alertas (8083)
cd backend-microservicios/ms-movimientos
.\gradlew.bat bootRun
```

---

## Cómo Funciona desde un Celular Físico vs. Emulador

| Modo de Ejecución | Host que usa Android (`RetrofitClient`) | Cómo conectar |
| :--- | :--- | :--- |
| **Emulador Android Studio** | `http://10.0.2.2:8081` *(8082 / 8083)* | Automático. `10.0.2.2` apunta al `localhost` de tu PC. |
| **Celular Físico por Cable USB** *(Recomendado en Duoc UC)* | `http://127.0.0.1:8081` *(8082 / 8083)* | Conecta el celular con Depuración USB activada y ejecuta `iniciar-microservicios.bat`. El script corre `adb reverse` y los datos viajan por el cable USB (funciona incluso si el Wi-Fi del laboratorio bloquea puertos). |

---

## Consolas H2 para Inspección en Vivo
* `ms-usuarios`: `http://localhost:8081/h2-console` ➔ JDBC URL: `jdbc:h2:file:./data/usuariosdb` | User: `sa` | Pass: *(vacío)*
* `ms-productos`: `http://localhost:8082/h2-console` ➔ JDBC URL: `jdbc:h2:file:./data/productos` | User: `sa` | Pass: *(vacío)*
* `ms-movimientos`: `http://localhost:8083/h2-console` ➔ JDBC URL: `jdbc:h2:file:./data/movimientosdb` | User: `sa` | Pass: *(vacío)*
