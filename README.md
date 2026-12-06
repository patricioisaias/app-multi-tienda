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

### Requisitos

- **Android Studio** (con Android SDK API 37 y JDK 17+).
- **Celular Android por USB** *(Depuración USB activa)* o **Emulador** de Android Studio.

### 1. Levantar los microservicios en local

Ejecuta en Windows el lanzador automático (detecta `JAVA_HOME`, levanta los puertos `8081`, `8082`, `8083` y configura `adb reverse` si hay un celular conectado por USB):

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

> **Modo nube (Render):** el build `debug` apunta automáticamente al backend local (`10.0.2.2` en emulador o `127.0.0.1` por USB) y el build `release` consume los servicios desplegados en Render. Consulta [`docs/RENDER_DESPLIEGUE.md`](docs/RENDER_DESPLIEGUE.md) para desplegar en la nube.

### 2. Ejecutar la app Android

1. Abre la carpeta `MultiTienda` en **Android Studio**.
2. Ejecuta **Sync Project with Gradle Files**.
3. Selecciona tu emulador o dispositivo físico y presiona **Run (`Shift + F10`)**.

---

## Pruebas, cobertura y compilación del APK firmado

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

# Compilar APK release firmado
.\gradlew.bat :app:assembleRelease
```

El APK firmado se encuentra en [`apk/multitienda-release-signed.apk`](apk/multitienda-release-signed.apk). Para estudiar la arquitectura, flujos y preguntas de defensa, revisa [`docs/GUIA_ESTUDIO_DEFENSA.md`](docs/GUIA_ESTUDIO_DEFENSA.md).
