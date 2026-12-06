# MultiTienda — App Mobile de Inventario Multi-Tienda con Microservicios

> **Institución:** Duoc UC — Escuela de Informática y Telecomunicaciones | CITT  
> **Asignatura:** `DSY1105` — Desarrollo de Aplicaciones Móviles (Evaluación Final Transversal)  
> **Caso:** BexAI — Inventario Descentralizado Multi-Tienda y Bodegas  
> **Arquitectura:** MVVM (*Model - View - ViewModel*) + *Repository Pattern (Offline-First)* + *Single-Activity* + POO Polimórfico + 3 Microservicios Spring Boot  
> **Tecnologías:** Kotlin `2.2.10`, Jetpack Compose (Material 3), Room 3 (SQLite), Retrofit `2.11.0`, OkHttp `4.12.0`, CameraX, Google ML Kit Barcode Scanning, Android Vibrator / VibratorManager API, JUnit 4 + MockK `1.13.13` + Robolectric `4.17` + JaCoCo, Spring Boot (Java `17` + JPA + H2), Docker / Render.

---

## Integrantes del Equipo

| Integrante | Responsabilidad Principal en el Proyecto |
| :--- | :--- |
| **Patricio Céspedes** | Autenticación, Registro de Usuarios, Jerarquía POO Polimórfica de 4 Roles (`PerfilAcceso`), Microservicio `ms-usuarios` (`8081`), Cliente Retrofit Base (`RetrofitClient` + `UsuarioApiService` + `MovimientoApiService`), Navegación Principal, Tests de Auth/Repositorios/POO y Firma APK (`.jks`) |
| **Daniel Aedo** | Persistencia Local Room v3 (`productos`, `movimientos`, `usuarios`), Recuperación de Contraseña, Catálogo CRUD, Conteo Físico, Control de Diferencias, Microservicio `ms-productos` (`8082`), Retrofit CRUD de Productos (`ProductoApiService`) y Tests de Catálogo/Ajuste/Historial/Recuperación |
| **Angelo Ponce** | Recursos Nativos (Cámara CameraX + ML Kit y Respuesta Háptica), Paleta Corporativa BexAI, Edición de Perfil, Dashboard Gerencial, Alertas de Quiebre, Microservicio `ms-movimientos` (`8083`), Consumo de API Externa (`mindicador.cl`) y Tests de Dashboard/Reposición |

---

## Credenciales y los 4 Perfiles de Acceso Diferenciados

La aplicación cuenta con **4 roles de usuario con privilegios diferenciados** gestionados mediante herencia y polimorfismo en [`PerfilAcceso.kt`](app/src/main/java/com/example/multitienda/modelo/PerfilAcceso.kt), más flujo completo de **Inicio de Sesión**, **Registro de Usuarios**, **Recuperación de Contraseña** y **Modificación de Perfil**:

| Rol / Perfil | Correo Corporativo | Contraseña | Nivel y Privilegios Habilitados en la Aplicación |
| :--- | :--- | :---: | :--- |
| **1. Operador de Terreno** | `test1@bexai.cl` / `operador@bexai.cl` | `1234` | • Seleccionar tienda o bodega activa<br>• **Escanear Producto** con cámara (CameraX + ML Kit)<br>• **Registrar Movimiento** directo (Entrada, Salida, Ajuste / Conteo)<br>• **Conteo Físico** y rectificación en pasillo |
| **2. Encargado de Bodega** | `test2@bexai.cl` / `bodega@bexai.cl` | `1234` | • Seleccionar tienda o bodega activa<br>• **Agregar, Editar y Eliminar Productos** del catálogo maestro<br>• **Consultar Stock Disponible** (Catálogo completo)<br>• **Control de Diferencias** (Sistema vs Físico)<br>• **Alertas de Reposición** y solicitud de abastecimiento |
| **3. Auditor de Calidad** | `test4@bexai.cl` / `auditor@bexai.cl` | `1234` | • Seleccionar sucursal auditada<br>• **Auditoría de Diferencias de Stock** (Fiscalización teórico vs físico)<br>• **Historial de Modificaciones** (Trazabilidad completa de transacciones)<br>• **Verificar Catálogo y Existencias** (Inspección y conteo verificador)<br>• **Exportar Informe de Auditoría** (CSV real compatible con Excel) |
| **4. Perfil Gerencial** | `test3@bexai.cl` / `gerente@bexai.cl` | `1234` | • **Tablero Analítico (Dashboard)** con KPIs en tiempo real y tipo de cambio USD<br>• **Auditoría de Existencias Globales**<br>• **Alertas de Quiebre de Stock**<br>• **Historial de Modificaciones** (Trazabilidad de toda la red)<br>• **Administración de Tiendas** habilitadas/suspendidas<br>• **Exportar Reportes** ejecutivos (CSV real desde Room + compartir) |

---

## Microservicios Backend Propios y Endpoints (`IE 3.1.2`)

El proyecto incluye **3 microservicios Spring Boot autónomos** en `backend-microservicios/`, con **H2 persistente en disco en local** (H2 en memoria bajo el perfil `render`) y pruebas de integración `MockMvc`:

| Microservicio | Puerto | Responsable | Endpoints REST Expuestos | Consola H2 |
| :--- | :---: | :--- | :--- | :--- |
| **[`ms-usuarios`](backend-microservicios/ms-usuarios/README.md)** | `8081` | Patricio Céspedes | `GET /api/usuarios`, `GET /api/usuarios/{id}`, `GET /api/usuarios/email/{email}`<br>`POST /api/usuarios/login`, `POST /api/usuarios/registro`, `PUT /api/usuarios/recuperar`, `PUT /api/usuarios/{id}`, `DELETE /api/usuarios/{id}`<br>`GET /api/tiendas`, `GET /api/tiendas/{id}`, `POST /api/tiendas`, `PUT /api/tiendas/{id}`, `DELETE /api/tiendas/{id}` | `http://localhost:8081/h2-console` |
| **[`ms-productos`](backend-microservicios/ms-productos/README.md)** | `8082` | Daniel Aedo | `GET /api/productos`, `GET /api/productos/{id}`, `GET /api/productos/codigo/{ean}`<br>`POST /api/productos`, `PUT /api/productos/{id}`, `PATCH /api/productos/{id}/stock`, `DELETE /api/productos/{id}` | `http://localhost:8082/h2-console` |
| **[`ms-movimientos`](backend-microservicios/ms-movimientos/README.md)** | `8083` | Angelo Ponce | `GET /api/movimientos`, `GET /api/movimientos/codigo/{ean}`, `POST /api/movimientos`, `DELETE /api/movimientos/{id}`<br>`GET /api/alertas/quiebres`, `GET /api/alertas/resumen` | `http://localhost:8083/h2-console` |

> **Arranque en 1 clic:** Haz doble clic en [`backend-microservicios/iniciar-microservicios.bat`](backend-microservicios/iniciar-microservicios.bat) (o ejecuta `.\backend-microservicios\iniciar-microservicios.ps1`). El script levanta los 3 microservicios en ventanas separadas y, si tienes un celular físico conectado por cable USB, ejecuta automáticamente `adb reverse` para los puertos `8081`, `8082` y `8083`.

---

## Backend en Render para la Demo (`release`)

Para la presentación con **celular + backend en la nube**, los 3 microservicios se
despliegan como **Render Web Services (Docker)** con H2 en memoria y puerto
dinámico. Los Dockerfiles y el blueprint [`render.yaml`](render.yaml) ya están en
el repositorio.

| Servicio | URL por defecto | Root Directory |
| :--- | :--- | :--- |
| `ms-usuarios` | `https://multitienda-usuarios.onrender.com` | `backend-microservicios/ms-usuarios` |
| `ms-productos` | `https://multitienda-productos.onrender.com` | `backend-microservicios/ms-productos` |
| `ms-movimientos` | `https://multitienda-movimientos.onrender.com` | `backend-microservicios/ms-movimientos` |

* **Build `debug`:** usa automáticamente el backend local (`10.0.2.2` o
  `127.0.0.1` con `adb reverse`).
* **Build `release`:** usa las URLs HTTPS de Render compiladas en `BuildConfig`.
* Si tus servicios tienen otro nombre, recompila el APK con
  `-PMULTITIENDA_USUARIOS_URL=...`, `-PMULTITIENDA_PRODUCTOS_URL=...` y
  `-PMULTITIENDA_MOVIMIENTOS_URL=...`.

La guía paso a paso, verificación de endpoints y solución de problemas está en
[`docs/RENDER_DESPLIEGUE.md`](docs/RENDER_DESPLIEGUE.md).

---


## APIs Externas Públicas Consumidas vía Retrofit (`IE 3.1.3`)

| Servicio | Endpoint | Método | Integración Visual en la App Android | Respaldo / Manejo de Errores |
| :--- | :--- | :---: | :--- | :--- |
| **Open Food Facts API v2** | `https://world.openfoodfacts.org/api/v2/product/{barcode}.json` | `GET` | Consulta en vivo de fichas de productos por código de barras (`Nombre`, `Marca`, `Categoría`, `Unidad/Contenido`) en [`ResultadoScannerScreen.kt`](app/src/main/java/com/example/multitienda/ui/screens/scanner/ResultadoScannerScreen.kt) y autocompletado en [`CrearProductoScreen.kt`](app/src/main/java/com/example/multitienda/ui/screens/inventario/CrearProductoScreen.kt) mediante [`OpenFoodFactsApiService.kt`](app/src/main/java/com/example/multitienda/data/remote/OpenFoodFactsApiService.kt) y [`ProductoExternoRepository.kt`](app/src/main/java/com/example/multitienda/data/repository/ProductoExternoRepository.kt). | Estados explícitos `Cargando`, `Encontrado`, `NoEncontrado` y `Error` con opción de reintento y carga manual sin bloquear la operación local. |
| **Mindicador.cl (Banco Central de Chile)** | `https://mindicador.cl/api/dolar` | `GET` | Consulta del Dólar Observado del día mediante [`ExternalCurrencyApiService.kt`](app/src/main/java/com/example/multitienda/data/remote/ExternalCurrencyApiService.kt). | Valor referencial automático (`$950 CLP`) sin interrumpir la UI ni los microservicios propios. |

---

## Funcionalidades e Indicadores de Logro Cubiertos al 100%

1. **POO: Herencia, Polimorfismo y Excepciones (`IE 1.3.1`):** Clase base abstracta `PerfilAcceso` con 4 subclases polimórficas (`PerfilOperador`, `PerfilBodega`, `PerfilAuditor`, `PerfilGerencial`) y manejo de excepciones (`try-catch`).
2. **Modularidad MVVM y Persistencia Local Room v3 (`IE 2.3.1`):** Base de datos SQLite `"base_productos"` (versión `3`) con 3 tablas (`productos`, `movimientos`, `usuarios`), consultas reactivas `Flow`, migración segura `2 -> 3` y persistencia de sucursales en `TiendaRepository`.
3. **Dos Recursos Nativos del Dispositivo (`IE 2.4.1`):**
   - **Cámara y Flash (`CAMERA`):** CameraX + Google ML Kit Barcode Scanning en `ScannerScreen.kt` con respaldo manual.
   - **Motor Háptico (`VIBRATE`):** `HapticFeedbackHelper.kt` compatible con `VibratorManager` (Android 12+) y `Vibrator`.
4. **Interfaz Completa, 4 Roles, Gestión de Cuenta y Tema Propio (`IE 3.1.1`):** 26 pantallas funcionales (Login, Registro, Recuperar Contraseña, Editar Perfil, Menú adaptativo, Escáner, Catálogo CRUD, Conteo, Diferencias, Historial, Dashboard, Alertas, Tiendas y Exportación CSV real), ícono corporativo propio **BexAI**, transiciones suaves en `NavHost` y paleta corporativa **BexAI** (`dynamicColor = false`).
5. **Integración Completa Retrofit *Offline-First* (`IE 3.1.2` y `IE 3.1.3`):** [`RetrofitClient.kt`](app/src/main/java/com/example/multitienda/data/remote/RetrofitClient.kt) con detección automática **Emulador** (`10.0.2.2`) vs **Celular Físico USB** (`127.0.0.1` + `adb reverse`), conectado a los 3 microservicios (`UsuarioApiService`, `ProductoApiService` con sincronización automática de catálogo y `GlobalExceptionHandler`, `MovimientoApiService`) y a `ExternalCurrencyApiService` (`mindicador.cl`).

---

## Pruebas Unitarias y Cobertura (`IE 3.2.1` — 12 Tests, ≥ 80%)

La app cuenta con **12 pruebas automatizadas** organizadas en **4 suites** (3 tests
por suite), cada una adaptada de las técnicas de los ejemplos entregados. Cada
test agrupa varios escenarios relacionados y conserva todas las aserciones:

| Suite | Tests | Enfoque |
| :--- | :---: | :--- |
| [`LogicaJunitTest.kt`](app/src/test/java/com/example/multitienda/LogicaJunitTest.kt) | 3 | Lógica pura con JUnit 4: polimorfismo de `PerfilAcceso`, métricas del dashboard, conversión CLP→USD, validación de reposición y `ProductoFormModel` (agrupa 9 escenarios). |
| [`AutenticacionMockkTest.kt`](app/src/test/java/com/example/multitienda/AutenticacionMockkTest.kt) | 3 | Login y registro con JUnit 4 + MockK + Coroutines Test, repositorio simulado y validación de estados de UI (agrupa 12 escenarios). |
| [`InventarioCoberturaTest.kt`](app/src/test/java/com/example/multitienda/InventarioCoberturaTest.kt) | 3 | Catálogo, ajustes, reposición, historial, perfil, tiendas, API externa y repositorios Offline-First (agrupa 40 escenarios). Es la suite que alimenta JaCoCo. |
| [`ProductoFormularioComposeTest.kt`](app/src/test/java/com/example/multitienda/ProductoFormularioComposeTest.kt) | 3 | Prueba de UI Compose con Robolectric: render, errores, callbacks, estado de carga y acciones (agrupa 7 escenarios). |
| **Total** | **12** | **100% aprobadas** |

**Cobertura JaCoCo del núcleo evaluado** (`ViewModel`, `Repository`,
`PerfilAcceso`, `ProductoFormModel` y `CurrencyExchangeProvider`):

* **Instrucciones:** `88,73%`
* **Líneas:** `94,48%`
* **Clases:** `93,33%`
* **Ramas:** `71,02%` *(la rúbrica exige ≥ 80% de lógica; se valida con instrucciones y líneas)*

```powershell
# Ejecutar las 12 pruebas de la app Android
.\gradlew.bat :app:testDebugUnitTest

# Generar reporte HTML/XML de JaCoCo
.\gradlew.bat :app:jacocoTestReport

# Verificar el umbral mínimo de 80% (falla la build si baja)
.\gradlew.bat :app:jacocoTestCoverageVerification

# Ejecutar tests de integración de los microservicios
Set-Location backend-microservicios\ms-usuarios; .\gradlew.bat test
Set-Location ..\ms-productos; .\mvnw.cmd test
Set-Location ..\ms-movimientos; .\gradlew.bat test
```

Reporte HTML: [`app/build/reports/jacoco/jacocoTestReport/html/index.html`](app/build/reports/jacoco/jacocoTestReport/html/index.html).


---

## Firma Digital y APK Firmado (`IE 3.3.1`)

* **APK firmado listo para instalar:** [`apk/multitienda-release-signed.apk`](apk/multitienda-release-signed.apk) *(verificado criptográficamente con `apksigner`: `APK Signature Scheme v2: true`, RSA 2048-bit)*.
* **Archivo Keystore `.jks`:** [`app/keystore/multitienda-release.jks`](app/keystore/multitienda-release.jks) *(configurado en `signingConfigs.release` dentro de [`app/build.gradle.kts`](app/build.gradle.kts))*.
* **Credenciales de firma (entrega académica EFT):**
  * **Alias:** `multitienda-release`
  * **Store Password / Key Password:** `bexai2026`
  * **Certificado DN:** `CN=BexAI MultiTienda, OU=DSY1105, O=DuocUC, L=Santiago, ST=RM, C=CL`
* **Comando para regenerar el APK firmado:** `.\gradlew.bat :app:assembleRelease`

---

## Evidencia de Trabajo Colaborativo y Commits (`IE 2.3.2`)

| Integrante | Usuario GitHub / Autor | Commits | Ramas Principales (Fases 1 a 5) |
| :--- | :--- | :---: | :--- |
| **Patricio Céspedes** | `Patricio Céspedes` (`patricioisaias`) | 32+ | `feat/fase1-patricio-poo-4roles`, `feat/fase3-patricio-ms-usuarios`, `feat/fase4-patricio-retrofit-usuarios`, `feat/fase5-patricio-tests-apk-firmado` |
| **Daniel Aedo** | `lich73` / `Daniel Aedo` | 22+ | `feat/fase1-daniel-usuarios-room`, `feat/fase2-daniel-recuperar-password`, `feat/fase3-daniel-microservicio-productos`, `feat/fase4-daniel-retrofit-productos`, `feat/fase5-daniel-tests-unitarios` |
| **Angelo Ponce** | `zhephirot` | 13+ | `feat/fase1-angelo-tema-visual`, `feat/fase2-angelo-editar-perfil`, `feat/fase3-angelo-ms-movimientos`, `feat/fase4-angelo-api-externa`, `feat/fase5-angelo-tests-docs` |

---

## Documentación Técnica y Planificación (`docs/`)

* [`docs/PLAN_ENTREGA_FINAL_EFT.md`](docs/PLAN_ENTREGA_FINAL_EFT.md) — Checklist de la rúbrica EFT y estado final de las 5 Fases.
* [`docs/GUIA_ESTUDIO_EQUIPO.md`](docs/GUIA_ESTUDIO_EQUIPO.md) — Guía maestra de estudio (MVVM, Room, Compose, recursos nativos y modificaciones en vivo).
* [`docs/PREGUNTAS_RONDA_TECNICA.md`](docs/PREGUNTAS_RONDA_TECNICA.md) — Mapa rápido *"¿Dónde está cada cosa en el código?"* con archivo y línea exacta.
* [`docs/RENDER_DESPLIEGUE.md`](docs/RENDER_DESPLIEGUE.md) — Guía de despliegue de los 3 microservicios en Render y recompilación del APK release.
* [`backend-microservicios/README.md`](backend-microservicios/README.md) — Guía de ejecución y pruebas de los 3 microservicios Spring Boot.

---

## Estructura del Proyecto (App Android + Microservicios)

```text
MultiTienda/
├── apk/
│   └── multitienda-release-signed.apk     # Ejecutable APK firmado (Release v2)
├── backend-microservicios/                # Backend propio en Spring Boot + H2
│   ├── iniciar-microservicios.bat         # Lanzador 1-clic (Windows) + adb reverse USB
│   ├── iniciar-microservicios.ps1         # Script PowerShell lanzador de los 3 puertos
│   ├── ms-usuarios/                       # MS-1 (Puerto 8081 - Patricio)
│   ├── ms-productos/                      # MS-2 (Puerto 8082 - Daniel)
│   └── ms-movimientos/                    # MS-3 (Puerto 8083 - Angelo)
├── docs/                                  # Guías de estudio, defensa y plan EFT
├── app/keystore/
│   └── multitienda-release.jks            # Llave de firma digital PKCS12 (RSA 2048)
└── app/src/
    ├── main/java/com/example/multitienda/
    │   ├── MainActivity.kt                # Actividad única contenedora
    │   ├── data/
    │   │   ├── local/                     # Room v3: AppDatabase, ProductoDAO, MovimientoDAO, UsuarioDAO
    │   │   ├── remote/                    # RetrofitClient, UsuarioApiService, ProductoApiService, MovimientoApiService, ExternalCurrencyApiService
    │   │   └── repository/                # ProductoRepository, MovimientoRepository, UsuarioRepository, TiendaRepository
    │   ├── modelo/                        # PerfilAcceso (POO), Producto, Movimiento, Usuario, ProductoFormModel
    │   ├── viewmodel/                     # Login, RecuperarPassword, EditarPerfil, Producto, Ajuste, Dashboard, Historial, Reposicion
    │   ├── util/                          # HapticFeedbackHelper
    │   └── ui/                            # components/, navigation/, theme/, screens/
    └── test/java/com/example/multitienda/ # 4 suites: JUnit, MockK, repositorios y Compose/Robolectric
```

---

## Pasos para Levantar el Proyecto (Android Studio Rabbit 2 y Rabbit 1 en Duoc UC)

### 1. Levantar los Microservicios Backend
1. Conecta tu celular Android por cable USB *(con Depuración USB activada)* o inicia tu emulador en Android Studio.
2. Haz doble clic en **`backend-microservicios/iniciar-microservicios.bat`** para levantar los puertos `8081`, `8082` y `8083` (configura `adb reverse` automáticamente si hay un celular conectado).

> Para la demo **celular + nube** no levantes el backend local: despliega los 3
> servicios en Render y usa el APK `release`, según
> [`docs/RENDER_DESPLIEGUE.md`](docs/RENDER_DESPLIEGUE.md).

### 2. Ejecutar la App Android
* **En Android Studio Rabbit 2 (Por defecto):** Clona el repo, abre el proyecto, ejecuta **Sync Project with Gradle Files** (`Ctrl + Shift + O`) y presiona **Run 'app'** (`Shift + F10`).
* **En PCs de Laboratorio Duoc UC (Android Studio Rabbit 1):**
  1. En `gradle/libs.versions.toml` (línea 2), cambia `agp = "9.5.0"` por la versión que indique el mensaje de Rabbit 1 (ej. `"9.4.0"` o `"9.1.0"`).
  2. Si cambias `gradle-9.6.0-bin.zip` en `gradle/wrapper/gradle-wrapper.properties`, borra la línea 4 (`distributionSha256Sum=...`).
  3. Si `optimization { ... }` en `app/build.gradle.kts` se marca en rojo, reemplázalo por `isMinifyEnabled = false`, y verifica tener **Android API 37** en **Tools ➔ SDK Manager**.

### Solución Rápida si el Emulador se Queda Pegado
En **Device Manager** haz clic en los tres puntos (`⋮`) al lado del emulador ➔ **Stop** ➔ **Cold Boot Now** (o **Wipe Data**) y vuelve a darle **Play (▶)**.
