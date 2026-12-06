# MultiTienda BexAI

Aplicación móvil Android para la gestión de inventario multisucursal con arquitectura **Offline-First** y backend en **microservicios Spring Boot**.

Permite administrar un **catálogo compartido de productos** (`Product`), **sucursales** (`Branch`) y **existencias independientes por sucursal** (`BranchInventory`), incorporando escaneo de códigos de barras, autocompletado con **Open Food Facts**, fotografías 1:1, control de roles, transferencias entre sucursales, auditoría de movimientos y tablero analítico gerencial.

---

## Funcionalidades principales

- **Inventario independiente por sucursal:** cada sucursal mantiene su propio stock actual y stock mínimo sin afectar al resto de la red.
- **Escaneo de códigos de barras y Open Food Facts:** lectura con cámara (CameraX + ML Kit) y autocompletado automático de nombre, marca, código y fotografía frontal al registrar productos (con categoría interna BexAi y sucursal seleccionadas manualmente).
- **Fotografías 1:1 de productos:** captura desde cámara, selección de galería, reemplazo, eliminación y persistencia en backend.
- **Control de acceso por roles:** permisos diferenciados en app Android y endpoints backend.
- **Auditoría completa y reportes:** historial con producto, stock anterior/nuevo, diferencia, usuario responsable, fecha/hora, sucursal y motivo, más exportación a CSV y Dashboard Gerencial en tiempo real.

---

## Roles y cuentas de prueba

| Rol | Correo | Contraseña | Acceso principal |
| :--- | :--- | :---: | :--- |
| **Operador de Terreno** | `test1@bexai.cl` | `1234` | Escáner, consultar stock de su sucursal, alertas de reposición y envío de solicitudes a bodega. |
| **Encargado de Bodega** | `test2@bexai.cl` | `1234` | Aprobar/modificar/rechazar solicitudes, modificar stock directo, transferencias entre sucursales y control de diferencias. |
| **Administrador** | `test4@bexai.cl` / `admin@bexai.cl` | `1234` | Gestión de usuarios, categorías y tiendas; alta/edición/eliminación de productos, fotografías y modificación directa de stock en todas las sucursales. |
| **Gerencial** | `test3@bexai.cl` | `1234` | Dashboard Business Intelligence consolidado con desglose por sucursal y exportación de reportes CSV. |

---

## Tecnologías

- **App Android:** Kotlin `2.2.10`, Jetpack Compose (Material 3), Navigation Compose, MVVM + StateFlow, Room 3 (`v7` SQLite), Retrofit 2 + OkHttp 4, CameraX + ML Kit Barcode Scanning, Vibrator / Haptic Feedback.
- **Backend:** 3 microservicios en Spring Boot (Java 17, Spring Data JPA, H2 Database, Docker / Render).
- **APIs externas:** [Open Food Facts API v2](https://world.openfoodfacts.org) (fichas e imágenes de productos por código de barras) y [Mindicador.cl](https://mindicador.cl/api/dolar) (dólar observado).
- **Pruebas:** JUnit 4, MockK, Coroutines Test, Compose UI + Robolectric, JaCoCo y Spring MockMvc.

---

## Estructura del repositorio

```text
MultiTienda/
├── app/                         # Aplicación Android (Compose + Room + Retrofit)
│   ├── keystore/                # Keystore de firma release (.jks)
│   └── src/
│       ├── main/java/.../       # data/, modelo/, viewmodel/, ui/, util/
│       └── test/java/.../       # 4 suites de pruebas unitarias y Compose UI
├── backend-microservicios/      # Microservicios Spring Boot
│   ├── ms-usuarios/             # Puerto 8081 — Usuarios, auth y tiendas
│   ├── ms-productos/            # Puerto 8082 — Catálogo, categorías, fotos e inventario por sucursal
│   ├── ms-movimientos/          # Puerto 8083 — Movimientos, auditoría y alertas
│   └── iniciar-microservicios.bat
├── apk/                         # APK release firmado listo para instalar
├── docs/
│   ├── GUIA_ESTUDIO_DEFENSA.md  # Guía completa de estudio y preparación de defensa
│   └── RENDER_DESPLIEGUE.md     # Guía de despliegue en Render (Docker)
└── render.yaml                  # Blueprint de despliegue en la nube
```

---

## Cómo levantar el proyecto

### Dos modos de ejecución (`debug` local vs `release` en Render)

La app detecta automáticamente el tipo de compilación en [`RetrofitClient.kt`](app/src/main/java/com/example/multitienda/data/remote/RetrofitClient.kt) (`BuildConfig.DEBUG`) para separar desarrollo local y demo en la nube sin editar código:

| Aspecto | Build `debug` (Local · Android Studio) | Build `release` (Nube · APK firmado) |
| :--- | :--- | :--- |
| **Backend** | Microservicios locales en tu PC (`8081`, `8082`, `8083`) | 3 microservicios Docker en **Render** (HTTPS) |
| **URLs automáticas** | Emulador: `http://10.0.2.2:PUERTO`<br>Celular USB (`adb reverse`): `http://127.0.0.1:PUERTO` | `https://multitienda-usuarios.onrender.com/`<br>`https://multitienda-productos.onrender.com/`<br>`https://multitienda-movimientos.onrender.com/` |
| **Timeouts OkHttp** | Cortos (`3 s` / `5 s`) para respaldo rápido Offline-First | Amplios (`30 s` / `60 s`) para absorber *cold start* de Render |
| **Logs HTTP** | Activos (`Level.BODY`) para depuración | Apagados (`Level.NONE`) por seguridad |
| **Uso recomendado** | Desarrollo, depuración y **Plan B local** sin internet | Demo en cualquier celular con Wi-Fi o datos móviles |

### Requisitos

- **Modo nube (Render):** solo un celular Android para instalar el APK firmado e internet.
- **Modo local:** **Android Studio** (Android SDK API 37 y JDK 17+) y celular Android por USB *(Depuración USB activa)* o emulador.

### Opción A — Levantar en modo nube (Render + APK `release`)

1. Verifica en el panel **Overview** de Render que los 3 servicios (`multitienda-usuarios`, `multitienda-productos`, `multitienda-movimientos`) estén en estado **Deployed / Live**.
2. **Calienta los servicios** 2 a 3 minutos antes de usar la app abriendo sus endpoints GET en el navegador (o por PowerShell) para despertar el plan gratuito:
   - `https://multitienda-usuarios.onrender.com/api/usuarios`
   - `https://multitienda-productos.onrender.com/api/productos`
   - `https://multitienda-movimientos.onrender.com/api/movimientos`
3. Instala [`apk/multitienda-release-signed.apk`](apk/multitienda-release-signed.apk) en el celular Android y abre la app.
4. Para **demostrar en vivo** que el celular consume la nube, abre la pestaña **Logs** de cualquier servicio en Render y realiza un login o ajuste de stock desde el celular: la petición aparecerá en tiempo real y se reflejará en los JSON públicos.

> Si tus servicios en Render tienen URLs personalizadas, consulta [`docs/RENDER_DESPLIEGUE.md`](docs/RENDER_DESPLIEGUE.md) para recompilar el APK con las variables `MULTITIENDA_*_URL`.

### Opción B — Levantar en modo local (PC + build `debug`)

1. **Levanta los 3 microservicios en local** ejecutando en Windows el lanzador automático (detecta `JAVA_HOME`, inicia los puertos `8081`, `8082`, `8083` y configura `adb reverse` si hay un celular por USB):

   ```powershell
   .\backend-microservicios\iniciar-microservicios.bat
   ```

   O levanta cada servicio manualmente:

   ```powershell
   # Usuarios y Tiendas (8081)
   cd backend-microservicios\ms-usuarios; .\gradlew.bat bootRun

   # Productos, Categorías, Imágenes e Inventario por Sucursal (8082)
   cd backend-microservicios\ms-productos; .\mvnw.cmd spring-boot:run

   # Movimientos y Alertas (8083)
   cd backend-microservicios\ms-movimientos; .\gradlew.bat bootRun
   ```

2. **Ejecuta la app Android en modo `debug`:**
   - Abre la carpeta `MultiTienda` en **Android Studio** y ejecuta **Sync Project with Gradle Files**.
   - Selecciona tu emulador o dispositivo físico y presiona **Run (`Shift + F10`)**.

---

## Pruebas, verificación en Render y compilación del APK firmado

- **App Android:** **12/12 pruebas aprobadas** en 4 suites (`LogicaJunitTest`, `AutenticacionMockkTest`, `InventarioCoberturaTest`, `ProductoFormularioComposeTest`).
- **Cobertura JaCoCo verificada (≥ 80%):** **85,32%** instrucciones · **91,14%** líneas · **80,22%** métodos · **94,74%** clases.
- **Microservicios backend:** **17/17 pruebas aprobadas** (`ms-usuarios`: 7 · `ms-productos`: 4 · `ms-movimientos`: 6).

```powershell
# Pruebas unitarias y Compose UI (Android)
.\gradlew.bat :app:testDebugUnitTest

# Reporte y verificación de cobertura JaCoCo (umbral mínimo 80%)
.\gradlew.bat :app:jacocoTestReport
.\gradlew.bat :app:jacocoTestCoverageVerification

# Pruebas de integración del backend
Set-Location backend-microservicios\ms-usuarios; .\gradlew.bat test
Set-Location ..\ms-productos; .\mvnw.cmd test
Set-Location ..\ms-movimientos; .\gradlew.bat test

# Verificar que los 3 microservicios en Render responden (PowerShell)
Invoke-RestMethod "https://multitienda-usuarios.onrender.com/api/usuarios" | Select-Object -First 1
Invoke-RestMethod "https://multitienda-productos.onrender.com/api/productos" | Select-Object -First 1
Invoke-RestMethod "https://multitienda-movimientos.onrender.com/api/movimientos" | Select-Object -First 1
Invoke-RestMethod -Method Post -Uri "https://multitienda-usuarios.onrender.com/api/usuarios/login" -ContentType "application/json" -Body '{"email":"test1@bexai.cl","password":"1234"}'

# Compilar APK release firmado (apuntando a Render)
.\gradlew.bat :app:assembleRelease
```

El APK firmado se encuentra en [`apk/multitienda-release-signed.apk`](apk/multitienda-release-signed.apk). Para estudiar la arquitectura, flujos y preguntas de defensa, revisa [`docs/GUIA_ESTUDIO_DEFENSA.md`](docs/GUIA_ESTUDIO_DEFENSA.md).
