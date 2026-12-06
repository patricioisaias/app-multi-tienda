# Guía Exhaustiva de Estudio y Defensa Técnica — MultiTienda BexAI (`DSY1105`)

> **Propósito:** Dominar de punta a punta **MultiTienda BexAI** para la **Evaluación Final Transversal (defensa individual de 15 minutos)**: qué hace cada archivo del repositorio, cómo viaja una acción del usuario desde la pantalla hasta Room/Spring Boot/Render, cómo ejecutar y defender pruebas, y **recetas paso a paso con código real** para las modificaciones en vivo que exige la rúbrica.

---

## Tabla de contenidos

1. [Mapa de la Rúbrica EFT (dónde está el puntaje)](#1-mapa-de-la-rúbrica-eft-dónde-está-el-puntaje)
2. [Visión general, Roles y Arquitectura Full-Stack](#2-visión-general-roles-y-arquitectura-full-stack)
3. [Dos Builds (`debug` local vs `release` Render) y Docker en la Nube](#3-dos-builds-debug-local-vs-release-render-y-docker-en-la-nube)
4. [Atlas Completo del Repositorio (qué hace cada archivo)](#4-atlas-completo-del-repositorio-qué-hace-cada-archivo)
   - [4.1 Raíz, Gradle, Docker y Documentación](#41-raíz-gradle-docker-y-documentación)
   - [4.2 App Android (`app/src/main/java/...`)](#42-app-android-appsrcmainjava)
   - [4.3 Pruebas Android (`app/src/test/java/...`)](#43-pruebas-android-appsrctestjava)
   - [4.4 Backend Spring Boot (`backend-microservicios/`) y Mapa de Endpoints](#44-backend-spring-boot-backend-microservicios-y-mapa-de-endpoints)
5. [Flujos End-to-End (Usuario → UI → ViewModel → Repository → Room/Backend)](#5-flujos-end-to-end-usuario--ui--viewmodel--repository--roombackend)
6. [Recetas Prácticas para Modificaciones en Tiempo Real (según Rúbrica)](#6-recetas-prácticas-para-modificaciones-en-tiempo-real-según-rúbrica)
7. [Pruebas Unitarias, Cobertura JaCoCo y Firma del APK](#7-pruebas-unitarias-cobertura-jacoco-y-firma-del-apk)
8. [Banco de Preguntas de Defensa y Respuestas Modelo](#8-banco-de-preguntas-de-defensa-y-respuestas-modelo)
9. [Checklist de los 15 Minutos de Defensa](#9-checklist-de-los-15-minutos-de-defensa)

---

## 1. Mapa de la Rúbrica EFT (dónde está el puntaje)

> **Regla crítica de la rúbrica:** si el proyecto **no ejecuta** al momento de defender, los ítems posteriores obtienen puntaje **0**. Además, **el 62% de la nota** se concentra en demostrar y modificar código en vivo.

| Indicador | Peso | Qué evalúa el docente | Dónde demostrarlo en MultiTienda BexAI |
| :--- | :---: | :--- | :--- |
| **IE 1.3.1** | **4%** | POO (clases, herencia, polimorfismo) y manejo de excepciones (`try-catch`) con feedback en UI. | `modelo/PerfilAcceso.kt`, `ProductoExternoRepository.kt`, `GlobalExceptionHandler.java`. |
| **IE 2.3.1** | **5%** | Demostrar/modificar en vivo una función de **almacenamiento local** (insertar, actualizar, recuperar). | `AppDatabase.kt`, `BranchInventoryDAO.kt`, `ProductoDAO.kt`, `InventarioSucursalRepository.kt`. |
| **IE 2.3.2** | **5%** | Explicar arquitectura (**MVVM + Repository**), persistencia local, GitHub y Trello. | Diagrama de capas + estructura de paquetes + ramas/commits + tablero Trello. |
| **IE 2.4.1** | **5%** | Explicar integración de **recursos nativos** (≥ 2), permisos y seguridad. | Cámara (`ScannerScreen`, `ProductoImageManager`, `FileProvider`) + Háptica (`HapticFeedbackHelper`) + `AndroidManifest.xml`. |
| **IE 2.4.2** | **5%** | Demostrar en vivo el **recurso nativo** en la UI y ajustar su presentación o lógica de carga. | Escanear código / tomar foto 1:1 / vibrar y ajustar `ProductoImagenCuadrada` o `ScannerScreen`. |
| **IE 3.1.1** | **5%** | Dominio del diseño visual (Material 3, navegación, formularios validados, animaciones, usabilidad). | `Color.kt`, `DesignTokens.kt`, `AppNavigation.kt`, `CustomTextField.kt`, `BotonAccion.kt`. |
| **IE 3.1.2** | **7%** | Explicar backend (entidades, controladores, rutas) y cómo lo consume la app (Retrofit + API externa). | `ms-usuarios`, `ms-productos`, `ms-movimientos`, `RetrofitClient.kt`, `OpenFoodFactsApiService`, `ExternalCurrencyApiService`. |
| **IE 3.1.3** | **12%** | **Construir/agregar en vivo** un formulario o componente visual con **validaciones propias** integrado al flujo. | `ProductoFormModel.kt` + `ProductoViewModel.kt` + `ProductoFormulario.kt` / `CustomTextField.kt` / `BexUiComponents.kt`. |
| **IE 3.1.4** | **20%** | **Modificar en vivo** una funcionalidad que afecte **app móvil + BD local o microservicio**. | Ej.: nuevo campo/regla en `Producto` / `BranchInventory` / `Movimiento` desde Spring Boot + Retrofit + Room + UI. |
| **IE 3.2.1** | **5%** | Explicar cómo las **pruebas unitarias** aportan a seguridad, estabilidad y confiabilidad. | 4 suites Android + 3 suites backend + JaCoCo **85,32%** instrucciones / **91,14%** líneas. |
| **IE 3.2.2** | **15%** | **Ejecutar en vivo** una prueba unitaria, explicar propósito, mocks y validar resultado. | `.\gradlew.bat :app:testDebugUnitTest` o Run en Android Studio sobre `AutenticacionMockkTest` / `LogicaJunitTest`. |
| **IE 3.3.1** | **5%** | Explicar paso a paso la **generación y firma del APK** (`.jks`, `build.gradle.kts`, `apksigner`). | `app/keystore/multitienda-release.jks`, `app/build.gradle.kts`, `apk/multitienda-release-signed.apk`. |
| **IE 3.3.2** | **7%** | Exponer **participación individual** con evidencia en GitHub (commits/ramas) y Trello. | Historial de commits por autor en GitHub + tarjetas en Trello. |

---

## 2. Visión general, Roles y Arquitectura Full-Stack

### ¿Qué problema resuelve MultiTienda BexAI?
Una cadena comercial con **4 sedes** (*Bodega Pudahuel Central `T-01`*, *Sucursal Santiago Centro `T-02`*, *Tienda Providencia `T-03`* y *Bodega Logística Sur `T-04`*) necesita compartir un **único catálogo maestro de productos**, pero manteniendo **existencias (`stockActual` y `stockMinimo`) completamente independientes por sucursal**, con trazabilidad auditable y operación continua incluso sin conexión a internet.

### Los 4 Roles (Polimorfismo en `PerfilAcceso.kt` + Doble Validación HTTP `403` en Backend)

| Rol | Clase Kotlin | Correo / Clave | Permisos clave | Bloqueos de seguridad |
| :--- | :--- | :--- | :--- | :--- |
| **Operador de Terreno** | `PerfilOperador` | `test1@bexai.cl` / `1234` | Elegir sucursal activa, escanear, ver stock de su sede, alertas y **enviar solicitudes** a bodega. | No modifica stock directo (bloqueado en UI y `403 Forbidden` en backend), no administra catálogo/usuarios. |
| **Encargado de Bodega** | `PerfilBodega` | `test2@bexai.cl` / `1234` | Elegir sucursal activa, aprobar/rechazar solicitudes, **modificar stock directo**, **transferir entre sucursales**, conteo físico y diferencias. | No envía solicitudes a bodega ni administra usuarios/tiendas/categorías. |
| **Administrador** | `PerfilAdmin` | `test4@bexai.cl` o `admin@bexai.cl` / `1234` | Alcance global: usuarios (soft delete), tiendas, categorías, CRUD de productos + fotos 1:1, consultar y **modificar stock** en todas las sucursales. | No puede cambiar su propio rol, auto-eliminarse ni borrar al último administrador. |
| **Gerencial** | `PerfilGerencial` | `test3@bexai.cl` / `1234` | Alcance global solo lectura: **Dashboard BI** en tiempo real (6 KPIs, desglose por sede, dólar observado, gráfico `Canvas`) y **exportación CSV**. | Solo lectura: no modifica stock, productos ni usuarios (`403` en backend). |

### Diagrama de Arquitectura (MVVM + Repository Offline-First + Microservicios)

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                         APP ANDROID (Kotlin + Compose)                  │
│                                                                         │
│  [ Screens / Composables ]  ← observa StateFlow · solo render y eventos │
│              │ llama funciones de usuario (onLogin, onGuardar, etc.)    │
│              ▼                                                          │
│  [ 11 ViewModels ]          ← validaciones, reglas, estado reactivo     │
│              │ corrutinas (viewModelScope.launch)                       │
│              ▼                                                          │
│  [ 7 Repositories ]         ← estrategia Offline-First + mapeo DTO      │
│         ┌────┴──────────────────────────────┐                           │
│         ▼                                   ▼                           │
│  [ Room 3 · SQLite v7 ]           [ RetrofitClient (OkHttp 4 + Gson) ]  │
│   6 tablas + 6 DAOs               Inyecta headers: X-User-Role / Email  │
│   (base_productos)                   │          │           │           │
└──────────────────────────────────────┼──────────┼───────────┼───────────┘
                                       │          │           │
              ┌────────────────────────┘          │           └──────────────────┐
              ▼                                   ▼                              ▼
  ┌───────────────────────┐        ┌────────────────────────────┐   ┌────────────────────────┐
  │  3 MICROSERVICIOS     │        │   OPEN FOOD FACTS API v2   │   │     MINDICADOR.CL      │
  │  Spring Boot + JPA H2 │        │  world.openfoodfacts.org   │   │  mindicador.cl/api/... │
  │  • ms-usuarios (8081) │        │  Autocompleta producto por │   │  Dólar observado para  │
  │  • ms-productos (8082)│        │  código EAN + foto frontal │   │  Dashboard Gerencial   │
  │  • ms-movimientos(8083│        └────────────────────────────┘   └────────────────────────┘
  │  Local PC  ó  Render  │
  └───────────────────────┘
```

### Modelo de Datos Multisucursal (`Product` · `Branch` · `BranchInventory`)
Por qué NO guardamos el stock directo en la tabla `productos`:
- Si el stock viviera en `productos`, modificar 10 unidades en *Pudahuel Central* alteraría el stock visible en *Providencia*.
- Al normalizar en **`productos`** (datos compartidos: código, nombre, marca, categoría, precio, foto), **`branches`** (`T-01`..`T-04`) y **`branch_inventory`** con índice único **`UNIQUE(productoId, sucursalId)`**, cada sucursal controla su propio `stockActual` y `stockMinimo`.
- Un producto puede existir en el catálogo sin tener stock en todas las sedes, y una transferencia descuenta en `(productoId, origenId)` y suma en `(productoId, destinoId)` dentro de una transacción (`@Transactional` en backend).

---

## 3. Dos Builds (`debug` local vs `release` Render) y Docker en la Nube

La app decide automáticamente a qué backend conectarse en [`RetrofitClient.kt`](../app/src/main/java/com/example/multitienda/data/remote/RetrofitClient.kt) usando `private val usandoBackendNube: Boolean = !BuildConfig.DEBUG`:

| Característica | Build `debug` (Android Studio / Local) | Build `release` (APK firmado / Render) |
| :--- | :--- | :--- |
| **Cuándo se usa** | Al correr desde Android Studio (`Run` / `installDebug`). Ideal para depurar y como **Plan B** sin internet. | Al generar el APK firmado (`assembleRelease`). Ideal para instalar en cualquier celular y probar con 4G/Wi-Fi. |
| **URLs backend** | Detecta automático:<br>• Emulador → `http://10.0.2.2:8081/8082/8083`<br>• Celular USB (`adb reverse`) → `http://127.0.0.1:8081/8082/8083`<br>• Wi-Fi opcional: `RetrofitClient.hostPersonalizado` | Inyectadas desde `app/build.gradle.kts` en `BuildConfig`:<br>• `https://multitienda-usuarios.onrender.com/`<br>• `https://multitienda-productos.onrender.com/`<br>• `https://multitienda-movimientos.onrender.com/` |
| **Timeouts OkHttp** | `3 s` conexión / `5 s` lectura-escritura (si el backend local está apagado, cae rápido a Room Offline-First). | `30 s` conexión / `60 s` lectura / `30 s` escritura (absorbe el *cold start* del plan gratuito de Render). |
| **Logs HTTP** | `HttpLoggingInterceptor.Level.BODY` (ves cada JSON en Logcat). | `HttpLoggingInterceptor.Level.NONE` (no expone datos en producción). |
| **Base de datos backend** | H2 local (`application.properties`, consola H2 habilitada en `/h2-console`). | H2 en memoria (`application-render.properties`, `SPRING_PROFILES_ACTIVE=render`, consola H2 deshabilitada, siembra datos demo en cada arranque). |

### Cómo funciona el despliegue en Render (Docker)
1. En la raíz está [`render.yaml`](../render.yaml) (Blueprint) que declara los 3 Web Services con `runtime: docker`, `plan: free`, `healthCheckPath` (`/api/usuarios`, `/api/productos`, `/api/movimientos`) y `SPRING_PROFILES_ACTIVE=render`.
2. Cada microservicio tiene su propio `Dockerfile` multi-stage:
   - **Etapa 1 (build):** compila el `.jar` con Gradle (`ms-usuarios`, `ms-movimientos`) o Maven (`ms-productos`) usando JDK 17.
   - **Etapa 2 (runtime):** copia solo el `.jar` a una imagen liviana JRE 17 y arranca con `-XX:MaxRAMPercentage=75.0` escuchando en el puerto dinámico `${PORT}` que asigna Render.
3. **Cómo demostrar Render en vivo al docente:**
   - Mostrar **Overview** con los 3 servicios en estado **Deployed / Live**.
   - Abrir los endpoints GET (`/api/usuarios`, `/api/productos`, `/api/movimientos`) en el navegador para ver los JSON en vivo (y de paso despertar las instancias).
   - Abrir la pestaña **Logs** de `multitienda-movimientos` o `multitienda-productos` y hacer un ajuste desde el celular con el APK `release`: la petición aparece en vivo en los logs de Render y el nuevo movimiento sale al refrescar `/api/movimientos`.

---

## 4. Atlas Completo del Repositorio (qué hace cada archivo)

### 4.1 Raíz, Gradle, Docker y Documentación

| Archivo / Carpeta | Qué hace |
| :--- | :--- |
| `app/build.gradle.kts` | Configuración principal Android: dependencias (Compose, Room 3 + KSP, Retrofit, CameraX, ML Kit, JUnit/MockK/Robolectric), URLs de Render en `BuildConfig`, firma `signingConfigs.release` y tareas `jacocoTestReport` / `jacocoTestCoverageVerification` (≥ 80%). |
| `gradle/libs.versions.toml` | Catálogo centralizado de versiones de librerías y plugins (Kotlin `2.2.10`, Compose BOM, Room `3.0.3`, Retrofit `2.11.0`, etc.). |
| `app/src/main/AndroidManifest.xml` | Declara permisos (`INTERNET`, `CAMERA`, `VIBRATE`), `usesCleartextTraffic="true"` (para HTTP local en debug), `windowSoftInputMode="adjustResize"`, `MainActivity` y el `FileProvider` para fotos con cámara. |
| `app/src/main/res/xml/file_paths.xml` | Rutas seguras autorizadas al `FileProvider` (`cache-path` / `files-path`) para guardar fotografías temporales y definitivas en almacenamiento privado. |
| `app/keystore/multitienda-release.jks` | Keystore RSA 2048-bit usado para firmar digitalmente el APK release. |
| `apk/multitienda-release-signed.apk` | APK compilado en modo `release` y firmado (esquema v2 verificado con `apksigner`). |
| `render.yaml` | Blueprint declarativo para crear y desplegar los 3 microservicios Docker en Render. |
| `backend-microservicios/iniciar-microservicios.bat` | Script Windows todo-en-uno: detecta `JAVA_HOME`, levanta los 3 microservicios locales (`8081`, `8082`, `8083`) y ejecuta `adb reverse` si hay celular conectado por USB. |
| `README.md` | Documentación principal del proyecto (resumen, roles, stack, cómo levantar en local/Render y cómo correr tests). |
| `docs/RENDER_DESPLIEGUE.md` | Guía detallada de despliegue, verificación y troubleshooting en Render. |
| `docs/GUIA_ESTUDIO_DEFENSA.md` | Esta guía de estudio y defensa técnica. |

---

### 4.2 App Android (`app/src/main/java/com/example/multitienda/`)

#### Punto de entrada
| Archivo | Qué hace |
| :--- | :--- |
| `MainActivity.kt` | Única Activity (*Single-Activity*). Activa `enableEdgeToEdge()`, aplica `MultiTiendaTheme`, mantiene un `SnackbarHostState` global conectado a `BexFeedbackBus` + vibración `HapticFeedbackHelper`, y monta `AppNavigation()`. |

#### `modelo/` — Entidades Room y Modelos de Dominio (8 archivos)
| Archivo | Qué hace |
| :--- | :--- |
| `PerfilAcceso.kt` | **POO (IE 1.3.1):** clase `abstract class PerfilAcceso` + 4 subclases polimórficas (`PerfilOperador`, `PerfilBodega`, `PerfilAdmin`, `PerfilGerencial`) que definen permisos (`puedeModificarStockDirecto()`, `puedeCrearProductos()`, etc.) y `desdeRol()` con `try-catch`. |
| `Producto.kt` | Entidad Room `@Entity(tableName = "productos")`: catálogo compartido (`id`, `codigoBarras`, `nombre`, `marca`, `categoria`, `precio`, `stock`, `stockMinimo`, `sucursalId`, `imagenUrl`). |
| `Branch.kt` | Entidad Room `@Entity(tableName = "branches")`: sucursales oficiales (`T-01` Pudahuel Central, `T-02` Santiago Centro, `T-03` Providencia, `T-04` Logística Sur) con nombre, tipo, dirección y `habilitada`. |
| `BranchInventory.kt` | Entidad Room `@Entity(tableName = "branch_inventory")` con índice `UNIQUE(productoId, sucursalId)` y el DTO de proyección `InventarioSucursalDetalle` (JOIN entre producto, sucursal e inventario). |
| `Categoria.kt` | Entidad Room `@Entity(tableName = "categorias")`: categorías internas administrables de BexAi (`Abarrotes`, `Bebidas`, `Limpieza`, etc.). |
| `Movimiento.kt` | Entidad Room `@Entity(tableName = "movimientos")`: registro de auditoría completo (`codigoBarras`, `nombreProducto`, `tipo`, `cantidad`, `stockAnterior`, `stockNuevo`, `diferencia`, `usuarioResponsable`, `motivo`, `estado`, `sucursalId`, `fecha`). |
| `Usuario.kt` | Entidad Room `@Entity(tableName = "usuarios")`: cuentas de usuario (`id`, `nombre`, `email`, `password`, `puesto`, `rol`, `activo` para soft delete). |
| `ProductoFormModel.kt` | `data class` inmutable con los valores de cada campo del formulario de producto, sus errores por campo (`errorCodigoBarras`, `errorNombre`, `errorCategoria`, `errorPrecio`, `errorStock`, `errorStockMinimo`) y banderas `guardando` / `guardado`. |

#### `data/local/` — Base de Datos Room 3 y DAOs (7 archivos)
| Archivo | Qué hace |
| :--- | :--- |
| `AppDatabase.kt` | Singleton de Room (`"base_productos"`, `version = 7`). Declara las 6 entidades, las migraciones reales incrementales (`MIGRACION_2_3` a `MIGRACION_6_7`) y el sembrado inicial (`seedData`). |
| `ProductoDAO.kt` | CRUD de `productos`, búsqueda por código de barras/ID, productos bajo stock y actualización masiva de categoría cuando se renombra/elimina una categoría. |
| `BranchDAO.kt` | Lista sucursales totales o habilitadas, inserción/actualización y cambio de estado (`habilitada`). |
| `BranchInventoryDAO.kt` | Consultas JOIN (`listarTodoDetallado`, `listarPorSucursal`, `listarBajoMinimoGlobal`, `listarBajoMinimoPorSucursal`), búsqueda por `(productoId, sucursalId)`, upsert de stock y transferencias locales. |
| `CategoriaDAO.kt` | CRUD local de `categorias` ordenadas alfabéticamente y verificación de duplicados. |
| `MovimientoDAO.kt` | Inserta movimientos, lista historial completo o filtrado por sucursal/estado (`PENDIENTE`), actualiza estado (aprobar/rechazar) y soporta auditoría. |
| `UsuarioDAO.kt` | Login local (fallback offline), listado de usuarios activos, edición de perfil, recuperación de contraseña y soft delete (`activo = 0`). |

#### `data/remote/` — Retrofit y APIs (8 archivos)
| Archivo | Qué hace |
| :--- | :--- |
| `RetrofitClient.kt` | Fábrica singleton de los 5 clientes Retrofit (3 microservicios propios + Mindicador + Open Food Facts). Gestiona sesión HTTP (`X-User-Role`, `X-User-Email`), cambio automático `debug`/`release`, timeouts diferenciados y resolución de URLs de imágenes. |
| `UsuarioApiService.kt` | Endpoints de `ms-usuarios`: `/api/usuarios` (login, registro, recuperar, mi-perfil, CRUD) y `/api/tiendas` (CRUD sucursales). |
| `ProductoApiService.kt` | Endpoints de `ms-productos`: CRUD `/api/productos`, ajuste rápido `PATCH /{id}/stock`, subida `Multipart` `POST /imagenes` y borrado `DELETE /{id}/imagen`. |
| `InventarioSucursalApiService.kt` | Endpoints multisucursal de `ms-productos`: `GET /api/sucursales`, `GET /api/inventario`, `PUT /api/inventario/sucursal/{branchId}/producto/{productoId}` y `POST /api/inventario/transferencias`. |
| `CategoriaApiService.kt` | Endpoints `/api/categorias` (`GET`, `POST`, `PUT`, `DELETE`) en `ms-productos`. |
| `MovimientoApiService.kt` | Endpoints de `ms-movimientos`: `/api/movimientos` (`GET`, `POST`, `PATCH /{id}/estado`, `DELETE`) y `/api/alertas/quiebres`. |
| `OpenFoodFactsApiService.kt` | API externa pública (`GET api/v2/product/{barcode}.json` con `User-Agent` propio) para autocompletar nombre, marca y foto frontal por código EAN. |
| `ExternalCurrencyApiService.kt` | API externa pública (`GET api/dolar` en `mindicador.cl`) + `CurrencyExchangeProvider` para convertir valorización de inventario de CLP a USD en el Dashboard. |

#### `data/repository/` — Capa Repository Offline-First (7 archivos)
| Archivo | Qué hace |
| :--- | :--- |
| `ProductoRepository.kt` | Coordina `ProductoDAO` + `ProductoApiService`. Guarda en Room primero, sube imagen `Multipart` si es archivo local, sincroniza CRUD con `ms-productos` y reconcilia catálogo remoto. |
| `InventarioSucursalRepository.kt` | Coordina `BranchDAO` + `BranchInventoryDAO` + `InventarioSucursalApiService`. Gestiona consultas por sede, modificación directa de stock por sucursal y transferencias entre sedes. |
| `CategoriaRepository.kt` | Coordina `CategoriaDAO` + `CategoriaApiService` + `ProductoDAO`. Maneja renombrado en cascada y reasignación segura a *"Sin categoría"* al eliminar. |
| `MovimientoRepository.kt` | Coordina `MovimientoDAO` + `MovimientoApiService`. Registra solicitudes/ajustes/transferencias con auditoría completa y sincroniza aprobaciones/rechazos. |
| `UsuarioRepository.kt` | Coordina `UsuarioDAO` + `UsuarioApiService`. Autentica contra backend con fallback offline a Room, gestiona registro, recuperación de clave, edición de perfil y administración de cuentas. |
| `TiendaRepository.kt` | Coordina `BranchDAO` + endpoints `/api/tiendas` de `ms-usuarios` para habilitar, suspender, editar o crear sucursales. |
| `ProductoExternoRepository.kt` | Consume `OpenFoodFactsApiService` con manejo exhaustivo de excepciones (`404`, `429`, `5xx`, `IOException`, `JsonParseException`) y retorna una jerarquía sellada `ResultadoProductoExterno`. |

#### `viewmodel/` — 11 ViewModels Reactivos (`StateFlow`)
| Archivo | Qué hace |
| :--- | :--- |
| `LoginViewModel.kt` | Valida correo/clave, ejecuta login, bloquea cuentas desactivadas, configura headers en `RetrofitClient` y expone `LoginUiState` (incluyendo acceso rápido por rol). |
| `ProductoViewModel.kt` | ViewModel central del inventario: catálogo, búsqueda en tiempo real (`combine`), inventario por sucursal, formulario crear/editar con validaciones por campo, integración con Open Food Facts, ajuste de stock, transferencias y eliminación. |
| `AjusteViewModel.kt` | Gestiona las solicitudes de movimiento enviadas por el **Operador de Terreno** (`FormularioAjusteScreen`) validando tipo, cantidad y motivo. |
| `SolicitudesBodegaViewModel.kt` | Gestiona la bandeja del **Encargado de Bodega**: lista solicitudes `PENDIENTE`, permite aprobar (ajustando stock de la sucursal), modificar cantidad o rechazar con motivo. |
| `HistorialViewModel.kt` | Expone historial de movimientos auditable con filtros por sucursal, tipo y texto. |
| `DashboardViewModel.kt` | Calcula en tiempo real los 6 KPIs ejecutivos desde `BranchInventory` y `Movimiento`, desglose por sucursal, distribución por categoría, tendencia diaria, alertas de quiebre y valorización USD vía `mindicador.cl`. |
| `AdminUsuariosViewModel.kt` | CRUD de usuarios para el Administrador, búsqueda, validaciones y reglas de protección (no auto-eliminarse ni quitar rol al último admin). |
| `AdminCategoriasViewModel.kt` | CRUD de categorías internas con validación de nombres vacíos/duplicados y sincronización en cascada. |
| `EditarPerfilViewModel.kt` | Permite a cualquier usuario editar su nombre, puesto o contraseña (`PUT /api/usuarios/mi-perfil/{id}`) sin alterar su rol. |
| `RecuperarPasswordViewModel.kt` | Valida correo existente y nueva contraseña para restablecer acceso (`PUT /api/usuarios/recuperar`). |
| `ReposicionViewModel.kt` | Gestiona la declaración de reposición de productos bajo mínimo y su registro como movimiento. |

#### `util/` — Utilidades Nativas y Feedback Global (3 archivos)
| Archivo | Qué hace |
| :--- | :--- |
| `BexFeedbackBus.kt` | Bus reactivo (`SharedFlow`) para disparar Snackbars globales tipados (`EXITO`, `INFO`, `ALERTA`, `ERROR`) desde cualquier pantalla o ViewModel. |
| `HapticFeedbackHelper.kt` | **Recurso nativo #2 (Vibración):** encapsula `VibratorManager` (Android 12+) y `Vibrator` legacy con patrones distintos según el tipo de evento (éxito corto, error doble). |
| `ProductoImageManager.kt` | **Recurso nativo #1 (Cámara/Galería + Almacenamiento privado):** crea URIs con `FileProvider`, decodifica/redimensiona fotos (máx. `1024px`), comprime a JPEG en `filesDir/product_images` y mantiene `LruCache` de bitmaps en memoria. |

#### `ui/theme/` — Sistema Visual Material 3 (4 archivos)
| Archivo | Qué hace |
| :--- | :--- |
| `Color.kt` | Paleta corporativa BexAI (azul marino primario, cian/turquesa acento, semánticos éxito/alerta/error, fondos limpios). |
| `DesignTokens.kt` | Tokens reutilizables (`BexSpacing`, `BexShapes`, elevaciones, radios de borde) para consistencia visual. |
| `Type.kt` | Escala tipográfica Material 3 (títulos, subtítulos, cuerpo, etiquetas numéricas). |
| `Theme.kt` | `MultiTiendaTheme` con `dynamicColor = false` para garantizar identidad visual propia en cualquier Android. |

#### `ui/components/` — 6 Componentes Reutilizables
| Archivo | Qué hace |
| :--- | :--- |
| `BexUiComponents.kt` | Kit de diseño BexAI: `BexTopBar`, `BexSectionHeader`, `BexCard`, `BexStatusBadge`, `BexInfoRow`, `BexEmptyState`, `BexActionCard`, `ProductoInfoCard` y `inferirUnidadMedida()`. |
| `BotonAccion.kt` | Botón corporativo principal con animación de escala/carga (`CircularProgressIndicator`) y deshabilitación segura. |
| `CustomTextField.kt` | Campo de texto Material 3 con manejo de errores por campo (borde rojo + ícono `Warning` + mensaje), `BringIntoViewRequester` para que el teclado nunca lo tape y `ImeAction.Next`/`Done`. |
| `ProductoCard.kt` | Tarjeta de producto en listas con foto cuadrada 1:1, SKU, precio CLP, sucursal, stock actual vs mínimo y badge de estado (`Normal` / `Bajo stock`). |
| `ProductoFormulario.kt` | Formulario completo reutilizado por Crear y Editar Producto: selector de fotografía 1:1, código de barras + botón escáner/Open Food Facts, nombre, marca, desplegable de **Categoría interna** (`ExposedDropdownMenuBox`), selector de **Sucursal**, precio, stock y stock mínimo. |
| `ProductoImagen.kt` | `ProductoImagenCuadrada` (renderiza foto local/URL con `aspectRatio(1f)`, bordes redondeados y placeholder) y `SelectorFotografiaProducto` (diálogo Cámara / Galería / Reemplazar / Eliminar). |

#### `ui/navigation/` — Enrutamiento Single-Activity (3 archivos)
| Archivo | Qué hace |
| :--- | :--- |
| `AppRoutes.kt` | Constantes de rutas principales (`SPLASH`, `LOGIN`, `REGISTRO`, `RECUPERAR_PASSWORD`, `TIENDAS`, `MENU`, `PERFIL`, `EDITAR_PERFIL`, `SCANNER`, `DASHBOARD`, `ADMIN_*`, `SOLICITUDES_BODEGA`, `EXPORTAR_REPORTES`, `DIFERENCIAS_STOCK`, `AJUSTE`, `RESUMEN`). |
| `AppNavigation.kt` | `NavHost` raíz con transiciones animadas (`slideInHorizontally + fadeIn`), estado de sesión en memoria (usuario, rol, tienda activa) y guardias de autorización por rol. |
| `InventarioNavigation.kt` | Subgrafo de inventario (`CATALOGO`, `CREAR`, `HISTORIAL`, `DETALLE`, `EDITAR`, `ELIMINAR`, `CONTEO`, `MODIFICAR_STOCK`). Enruta el tap en un producto según rol (Operador → Solicitud; Bodega/Admin → Modificar Stock directo) y bloquea acceso no autorizado a `MODIFICAR_STOCK`. |

#### `ui/screens/` — Las 28 Pantallas por Módulo
- **`auth/` (4):** `SplashScreen.kt` (animación inicial + salto a login), `LoginScreen.kt` (acceso rápido por perfil + formulario validado), `RegistroUsuarioScreen.kt` (alta de cuenta validada), `RecuperarPasswordScreen.kt` (restablecimiento de clave).
- **`home/` (4):** `SeleccionTiendaScreen.kt` (elección de sede activa para Operador/Bodega), `MenuPrincipalScreen.kt` (menú adaptativo según `PerfilAcceso` + KPIs rápidos), `PerfilUsuarioScreen.kt` (ficha del usuario y cierre de sesión), `EditarPerfilScreen.kt` (modificación de perfil propio).
- **`inventario/` (10):** `CatalogoProductosScreen.kt` (stock disponible por sucursal, buscador y chips de filtro), `CrearProductoScreen.kt` (alta con escáner + Open Food Facts + foto 1:1), `EditarProductoScreen.kt` (edición de catálogo y foto), `DetalleProductoScreen.kt` (ficha detallada + stock por sede), `ModificarStockScreen.kt` (ajuste directo exclusivo por sucursal + motivos rápidos + transferencia entre sucursales), `ConfirmarEliminarScreen.kt` (confirmación segura de borrado), `HistorialMovimientosScreen.kt` (auditoría filtrable), `SolicitudesBodegaScreen.kt` (bandeja de aprobación/rechazo para Bodega), `ConteoFisicoScreen.kt` (toma de inventario físico), `DiferenciasStockScreen.kt` (control de brechas entre conteo y sistema).
- **`operador/` (2):** `FormularioAjusteScreen.kt` (solicitud de entrada/salida/ajuste enviada a Bodega), `ResumenMovimientoScreen.kt` (comprobante visual tras registrar solicitud).
- **`admin/` (2):** `AdminUsuariosScreen.kt` (gestión de cuentas, roles y soft delete con protección de sesión actual), `AdminCategoriasScreen.kt` (CRUD de categorías internas).
- **`gerencial/` (5):** `DashboardGerencialScreen.kt` (BI ejecutivo en tiempo real con filtros, 6 KPIs, dólar observado, gráfico `Canvas` y comparativa por sucursal), `AdminTiendasScreen.kt` (gestión de sucursales), `AlertasQuiebreScreen.kt` (productos bajo mínimo o en 0), `DeclararReposicionScreen.kt` (reposición de artículos críticos), `ExportarReportesScreen.kt` (generación y envío de CSV real con BOM UTF-8).
- **`scanner/` (3):** `ScannerScreen.kt` (**CameraX + ML Kit** en tiempo real con linterna y botón de entrada manual), `EntradaManualCodigoScreen.kt` (respaldo si el código está dañado), `ResultadoScannerScreen.kt` (muestra el producto encontrado o permite crearlo).

---

### 4.3 Pruebas Android (`app/src/test/java/com/example/multitienda/`)

| Archivo | Framework | Qué valida |
| :--- | :--- | :--- |
| `LogicaJunitTest.kt` | JUnit 4 puro | Polimorfismo y matriz de permisos de los 4 roles (`PerfilAcceso`), métricas de dashboard, conversión CLP/USD y lógica de reposición. |
| `AutenticacionMockkTest.kt` | JUnit 4 + MockK + Coroutines | `LoginViewModel` (éxito, clave mala, inexistente, cuenta desactivada), registro y validaciones sin red ni SQLite real. |
| `InventarioCoberturaTest.kt` | JUnit 4 + MockK + Coroutines | 50 escenarios consolidados: CRUD catálogo, `BranchInventory` independiente por sucursal, transferencias, auditoría, categorías, usuarios, Open Food Facts (200/sin foto/404/429/duplicado), Mindicador, subida de fotos y Dashboard BI. |
| `ProductoFormularioComposeTest.kt` | Compose UI Test + Robolectric | Renderizado real de `ProductoFormulario`, desplegable de categorías, mensajes de error en `CustomTextField`, estado `guardando` y callbacks sin necesidad de emulador. |
| `util/MainDispatcherRule.kt` | Coroutines Test | Regla JUnit que reemplaza `Dispatchers.Main` por un `TestDispatcher` determinista en las pruebas de ViewModels. |

---

### 4.4 Backend Spring Boot (`backend-microservicios/`) y Mapa de Endpoints

Todos los microservicios comparten la misma estructura limpia: `model/` (entidades JPA), `repository/` (`JpaRepository`), `service/` (lógica y `@Transactional`), `controller/` (API REST + validación de `X-User-Role`), `dto/` (contratos JSON), `exception/GlobalExceptionHandler.java` (errores HTTP uniformes en JSON), `config/` (`DataSeeder` / migraciones / CORS), `application.properties` (local), `application-render.properties` (nube) y `Dockerfile`.

#### 1. `ms-usuarios` (Puerto local `8081` · Gradle · 7 tests MockMvc)
- **Entidades:** `UsuarioEntity` (`usuarios`), `TiendaEntity` (`tiendas`).
- **Servicio único:** `UsuarioTiendaService`.
- **Endpoints:**
  - `UsuarioController` (`/api/usuarios`): `GET /`, `GET /{id}`, `GET /email/{email}`, `POST /login`, `POST /registro`, `PUT /recuperar`, `PUT /mi-perfil/{id}`, `PUT /{id}` (Admin), `DELETE /{id}` (soft delete, Admin).
  - `TiendaController` (`/api/tiendas`): `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `DELETE /{id}`.

#### 2. `ms-productos` (Puerto local `8082` · Maven · 4 tests MockMvc)
- **Entidades:** `Producto`, `Branch`, `BranchInventory` (único por `(productoId, sucursalId)`), `Categoria`.
- **Servicios:** `ProductoService`, `BranchInventoryService` (`@Transactional` en transferencias), `CategoriaService`, `ProductoImagenService` (almacenamiento de fotos).
- **Config extra:** `BranchInventoryMigrationConfig` (migra productos heredados a su sucursal original sin duplicar), `CorsConfig`, `DataSeeder`.
- **Endpoints:**
  - `ProductoController` (`/api/productos`): `GET /`, `GET /codigo/{ean}`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/stock`, `DELETE /{id}`, `POST /imagenes` (`multipart/form-data`), `GET /imagenes/{nombreArchivo}`, `DELETE /{id}/imagen`.
  - `InventarioSucursalController` (`/api`): `GET /sucursales`, `GET /inventario`, `GET /inventario/sucursal/{branchId}`, `GET /inventario/producto/{productoId}`, `PUT /inventario/sucursal/{branchId}/producto/{productoId}`, `POST /inventario/transferencias`.
  - `CategoriaController` (`/api/categorias`): `GET /`, `POST /`, `PUT /{id}`, `DELETE /{id}`.

#### 3. `ms-movimientos` (Puerto local `8083` · Gradle · 6 tests MockMvc)
- **Entidades:** `MovimientoEntity` (`movimientos`), `ProductoAlertaEntity` (`producto_alerta`).
- **Servicio:** `MovimientoAlertaService`.
- **Endpoints:**
  - `MovimientoController` (`/api/movimientos`): `GET /`, `GET /codigo/{ean}`, `POST /`, `PATCH /{id}/estado` (aprobar/rechazar solicitud), `DELETE /{id}`.
  - `AlertaController` (`/api/alertas`): `GET /quiebres`, `GET /resumen`.

---

## 5. Flujos End-to-End (Usuario → UI → ViewModel → Repository → Room/Backend)

### Flujo 1: Inicio de sesión y propagación de seguridad
1. **Usuario:** abre `LoginScreen`, ingresa correo y clave (o toca un botón de acceso rápido) y presiona `Ingresar`.
2. **UI → ViewModel:** `LoginScreen` invoca `loginViewModel.iniciarSesion()`. El ViewModel valida formato de correo y que la clave no esté vacía (si falla, actualiza `LoginUiState` y `CustomTextField` se pinta rojo).
3. **Repository:** `UsuarioRepository.login()` llama `POST /api/usuarios/login` en `ms-usuarios`. Si no hay red, hace fallback a `UsuarioDAO.buscarPorEmail()` en Room. Verifica `activo == true` (si está desactivado, rechaza con mensaje claro).
4. **Sesión y Navegación:** se ejecuta `RetrofitClient.configurarSesion(rol, email)` —a partir de ese instante, **el interceptor de OkHttp inyecta `X-User-Role` y `X-User-Email` en todas las llamadas a los 3 microservicios**. `AppNavigation` evalúa `PerfilAcceso.desdeRol(rol)`: si es Operador/Bodega pide elegir sede (`SeleccionTiendaScreen`); si es Admin/Gerencial pasa directo a `MenuPrincipalScreen`.

### Flujo 2: Consultar Stock y Modificar Stock Exclusivo por Sucursal + Auditoría
1. **Usuario:** entra a `CatalogoProductosScreen`. Si es Operador/Bodega ve solo `inventarioPorSucursal(tiendaActiva)`; si es Admin ve `inventarioGlobal` con filtro por sede. Toca un producto (ej. *Agua Mineral 500ml* en *Bodega Pudahuel Central*).
2. **Enrutamiento por rol (`InventarioNavigation.kt`):**
   - `PerfilOperador` → navega a `FormularioAjusteScreen` (solo puede enviar una **solicitud**).
   - `PerfilBodega` o `PerfilAdmin` (`puedeModificarStockDirecto() == true`) → navega a `ModificarStockScreen(productoId, sucursalId)`.
3. **UI → ViewModel:** el usuario elige modo (`Nuevo stock`, `Sumar (+)` o `Restar (-)`), escribe cantidad, selecciona motivo (ej. *Conteo físico*) y confirma. `ProductoViewModel` valida que el stock resultante no sea negativo y que el motivo no esté vacío.
4. **Persistencia Offline-First:**
   - **Room local:** `InventarioSucursalRepository` actualiza únicamente la fila `(productoId, sucursalId)` en `branch_inventory` y `MovimientoRepository` inserta el movimiento auditable (`stockAnterior`, `stockNuevo`, `diferencia`, `usuarioResponsable`, `sucursalId`, `motivo`) en `movimientos`.
   - **Backend (Local o Render):** envía `PUT /api/inventario/sucursal/{branchId}/producto/{productoId}` a `ms-productos` (que valida `X-User-Role` → `403` si fuera Operador/Gerencial) y `POST /api/movimientos` a `ms-movimientos`.
5. **Feedback visual + háptico:** `BexFeedbackBus.publicar(EXITO, ...)` dispara el `Snackbar` en `MainActivity` y `HapticFeedbackHelper` genera una vibración corta de confirmación. Al observar `Flow` desde Room, toda la UI se recompone sola con el stock actualizado.

### Flujo 3: Transferencia entre sucursales
1. En `ModificarStockScreen`, Bodega o Admin abre **Transferir a otra sucursal**, elige sede destino ≠ sede origen y cantidad ≤ stock actual.
2. En backend, `POST /api/inventario/transferencias` ejecuta `BranchInventoryService.transferir()` anotado con `@Transactional`: descuenta origen, suma/crea destino y, si falla cualquier paso, hace *rollback* automático para no dejar stock descuadrado.
3. En la app y `ms-movimientos` quedan registrados ambos movimientos de auditoría (salida en origen y entrada en destino).

### Flujo 4: Escaneo + Open Food Facts + Fotografía 1:1
1. En `CrearProductoScreen`, el usuario toca el botón del escáner → abre `ScannerScreen`.
2. **Recurso nativo Cámara:** se verifica/solicita permiso `Manifest.permission.CAMERA`. `CameraX` (`PreviewView` + `ImageAnalysis`) entrega cada frame a **ML Kit `BarcodeScanning`**. Al leer un EAN, vibra (`HapticFeedbackHelper`) y retorna el código.
3. **Búsqueda externa segura:** `ProductoViewModel` primero verifica en Room si el código ya existe (`DuplicadoLocal` para no sobrescribir). Si es nuevo, `ProductoExternoRepository` llama `GET https://world.openfoodfacts.org/api/v2/product/{barcode}.json` dentro de `try-catch` (controlando 404, 429, sin red y JSON inválido).
4. **Autocompletado parcial intencional:** rellena código, nombre, marca y URL de foto frontal; el usuario **siempre elige manualmente** la categoría interna BexAi y la sucursal.
5. **Fotografía 1:1:** en `SelectorFotografiaProducto`, si el usuario toma foto (`FileProvider` + `TakePicture`) o elige de galería (`GetContent`), `ProductoImageManager` la comprime a máx. `1024px` JPEG en `filesDir/product_images`. Al guardar, `ProductoRepository` sube el archivo por `Multipart` a `POST /api/productos/imagenes` en `ms-productos` y persiste la `imagenUrl`.

### Flujo 5: Solicitud de Operador → Aprobación de Bodega
1. Operador llena `FormularioAjusteScreen` → `AjusteViewModel` guarda un `Movimiento` con `estado = "PENDIENTE"` en Room y `POST /api/movimientos`.
2. Encargado de Bodega entra a `SolicitudesBodegaScreen` → `SolicitudesBodegaViewModel` lista los `PENDIENTE` de su sede. Al aprobar, actualiza `branch_inventory` con la cantidad confirmada y llama `PATCH /api/movimientos/{id}/estado` cambiando el estado a `"APROBADO"`.

### Flujo 6: Dashboard Gerencial BI + Mindicador.cl + Exportación CSV
1. `DashboardGerencialScreen` colecta el `StateFlow` de `DashboardViewModel`, que combina `BranchInventoryDAO.listarTodoDetallado()` + `MovimientoDAO` + `ExternalCurrencyApiService` (`GET https://mindicador.cl/api/dolar`).
2. Calcula los 6 KPIs (valor total CLP + equivalente USD, disponibilidad %, bajo stock, sin stock, movimientos, solicitudes pendientes), dibuja tendencias en `Canvas` nativo de Compose y permite filtrar por sucursal/categoría/período.
3. `ExportarReportesScreen` genera un archivo `.csv` con BOM UTF-8 (para que Excel lea tildes y ñ sin romperse) y lo comparte mediante `Intent.ACTION_SEND` + `FileProvider`.

---

## 6. Recetas Prácticas para Modificaciones en Tiempo Real (según Rúbrica)

> **Consejo clave de la rúbrica:** *"Puedes escribir en una hoja los pasos a seguir antes de ejecutarlos."* Antes de tocar código frente al docente, anuncia en voz alta los archivos que vas a modificar (ej. *"Voy a tocar el modelo de formulario, la validación en el ViewModel y el campo visual en Compose"*). Eso demuestra dominio arquitectónico inmediato.

### Receta 1 (`IE 3.1.3` — 12%): Agregar un campo nuevo con validación a un formulario
**Escenario típico:** *"Agrégale un campo `ubicación en pasillo` (o `observación`) obligatorio de mínimo 3 caracteres al formulario de producto y muestra error si queda inválido."*

1. **Modelo de estado — [`modelo/ProductoFormModel.kt`](../app/src/main/java/com/example/multitienda/modelo/ProductoFormModel.kt):**
   ```kotlin
   // Agregar el valor y su mensaje de error al data class
   val pasillo: String = "",
   val errorPasillo: String? = null,
   ```
2. **Lógica y validación fuera de la UI — [`viewmodel/ProductoViewModel.kt`](../app/src/main/java/com/example/multitienda/viewmodel/ProductoViewModel.kt):**
   ```kotlin
   // 1) Handler al escribir (limpia el error mientras corrige)
   fun onPasilloChange(valor: String) {
       _formState.update { it.copy(pasillo = valor, errorPasillo = null) }
   }

   // 2) Dentro de la función de validación antes de guardar:
   val errorPasillo = when {
       estado.pasillo.isBlank() -> "La ubicación en pasillo es obligatoria"
       estado.pasillo.trim().length < 3 -> "Ingresa al menos 3 caracteres (ej. P-04)"
       else -> null
   }
   // Incluir `errorPasillo != null` en el chequeo `hayErrores` y en `_formState.update { it.copy(errorPasillo = errorPasillo) }`
   ```
3. **Interfaz Compose — [`ui/components/ProductoFormulario.kt`](../app/src/main/java/com/example/multitienda/ui/components/ProductoFormulario.kt):**
   ```kotlin
   CustomTextField(
       value = form.pasillo,
       onValueChange = onPasilloChange,
       label = "Ubicación / Pasillo",
       isError = form.errorPasillo != null,
       errorMessage = form.errorPasillo
   )
   ```
4. **Conectar el callback** en `CrearProductoScreen.kt` y `EditarProductoScreen.kt` pasando `onPasilloChange = viewModel::onPasilloChange`.
5. **Demostrar en vivo:** deja el campo vacío o escribe `"A1"`, toca Guardar → se pinta rojo con ícono de advertencia y mensaje; escribe `"Pasillo B2"` → valida y pasa.

---

### Receta 2 (`IE 3.1.3` — 12%): Agregar un nuevo componente visual o filtro a una pantalla (`Card`, `Button`, `FilterChip`, `LazyColumn`)
**Escenario típico:** *"Agrega una tarjeta resumen o un chip de filtro nuevo en el catálogo (por ejemplo: 'Sin stock (0 uds)' o 'Precio > $5.000')."*

1. En [`ui/screens/inventario/CatalogoProductosScreen.kt`](../app/src/main/java/com/example/multitienda/ui/screens/inventario/CatalogoProductosScreen.kt), agrega un estado local (o en ViewModel):
   ```kotlin
   var soloSinStock by remember { mutableStateOf(false) }
   ```
2. Agrega un `FilterChip` junto a los chips existentes:
   ```kotlin
   FilterChip(
       selected = soloSinStock,
       onClick = { soloSinStock = !soloSinStock },
       label = { Text("Sin stock (0)") }
   )
   ```
3. Aplica el filtro sobre la lista que alimenta el `LazyColumn`:
   ```kotlin
   val filtrados = remember(listaBase, soloSinStock) {
       if (soloSinStock) listaBase.filter { it.stockActual == 0 } else listaBase
   }
   ```
4. Si piden una tarjeta resumen (`Card`), reutiliza [`BexCard`](../app/src/main/java/com/example/multitienda/ui/components/BexUiComponents.kt) + `BexStatusBadge` encima del `LazyColumn` mostrando `filtrados.size` y la suma de `filtrados.sumOf { it.stockActual }`.

---

### Receta 3 (`IE 2.3.1` — 5%): Modificar o agregar una función de almacenamiento local (Room)
**Escenario típico:** *"Agrega una consulta en Room que traiga solo los productos con stock en cero en la sucursal activa (o agrega un método para resetear el stock mínimo)."*

1. **DAO — [`data/local/BranchInventoryDAO.kt`](../app/src/main/java/com/example/multitienda/data/local/BranchInventoryDAO.kt):**
   ```kotlin
   @Query("""
       SELECT bi.id AS inventarioId, p.id AS productoId, p.codigoBarras, p.nombre, p.marca,
              p.categoria, p.precio, p.imagenUrl, bi.sucursalId, b.nombre AS sucursalNombre,
              bi.stockActual, bi.stockMinimo, bi.fechaActualizacion
       FROM branch_inventory bi
       INNER JOIN productos p ON p.id = bi.productoId
       INNER JOIN branches b ON b.id = bi.sucursalId
       WHERE bi.sucursalId = :sucursalId AND bi.stockActual = 0
       ORDER BY p.nombre ASC
   """)
   fun listarSinStockPorSucursal(sucursalId: String): Flow<List<InventarioSucursalDetalle>>
   ```
2. **Repository — [`data/repository/InventarioSucursalRepository.kt`](../app/src/main/java/com/example/multitienda/data/repository/InventarioSucursalRepository.kt):**
   ```kotlin
   fun sinStockPorSucursal(sucursalId: String): Flow<List<InventarioSucursalDetalle>> =
       branchInventoryDAO.listarSinStockPorSucursal(sucursalId)
   ```
3. **Explicar al docente:** Room devuelve un `Flow`, por lo que SQLite notifica automáticamente a la UI cada vez que cambia una fila en `branch_inventory` sin recargar manualmente.

---

### Receta 4 (`IE 2.4.2` — 5%): Ajustar en vivo un recurso nativo en la interfaz
**Escenario típico:** *"Cambia cómo se presenta la foto tomada con cámara (ej. forma circular o borde de color) o agrega feedback visual/háptico al escanear."*

- **Ajuste en fotografía 1:1 ([`ui/components/ProductoImagen.kt`](../app/src/main/java/com/example/multitienda/ui/components/ProductoImagen.kt)):**
  - Cambia `shape = RoundedCornerShape(12.dp)` por `CircleShape` (o agrega `.border(2.dp, MaterialTheme.colorScheme.primary, shape)`), ejecuta, toma una foto con cámara/galería y muestra el cambio inmediato.
- **Ajuste en escáner ([`ui/screens/scanner/ScannerScreen.kt`](../app/src/main/java/com/example/multitienda/ui/screens/scanner/ScannerScreen.kt)):**
  - Muestra un `BexStatusBadge` cuando `linternaActiva == true` (*"Linterna encendida"*) o cambia el color del marco visor de verde a cian al detectar un código.
- **Ajuste en háptica ([`util/HapticFeedbackHelper.kt`](../app/src/main/java/com/example/multitienda/util/HapticFeedbackHelper.kt)):**
  - Ajusta la duración de vibración (ej. de `50L` a `120L` ms) o agrega un patrón nuevo en `VibrationEffect.createWaveform(...)` y pruébalo al guardar un ajuste.

---

### Receta 5 (`IE 3.1.4` — 20% · ¡La más importante!): Modificación Full-Stack (App + BD + Microservicio)
**Escenario típico:** *"Modifica el sistema para que un ajuste de stock o un producto soporte un nuevo dato/regla (ej. un campo `proveedor` en Producto, o un endpoint nuevo `GET /api/productos/sin-stock`, o una regla de negocio que rechace precios menores a $100 tanto en la app como en el microservicio)."*

#### Ejemplo A (rápido, seguro y de altísimo impacto): Agregar una regla de negocio + nuevo endpoint en microservicio y consumirlo desde la app
Supón que piden: *"Agrega en `ms-productos` un endpoint que devuelva los productos bajo un precio máximo (o los productos sin stock) y consúmelo desde Android"*, o *"Valida en backend y frontend que no se permitan precios mayores a $10.000.000"*:

1. **Backend — `ms-productos`:**
   - En `ProductoRepository.java`:
     ```java
     List<Producto> findByPrecioLessThanEqual(Double precioMax);
     ```
   - En `ProductoService.java`: valida la regla (si `precio > 10_000_000` lanza `IllegalArgumentException`, que `GlobalExceptionHandler` convierte automáticamente en `HTTP 400 Bad Request` con JSON claro) y expone `listarHastaPrecio(Double max)`.
   - En `ProductoController.java`:
     ```java
     @GetMapping("/precio-max/{max}")
     public List<Producto> listarHastaPrecio(@PathVariable Double max) {
         return productoService.listarHastaPrecio(max);
     }
     ```
   - Reinicia `ms-productos` (`8082`) y verifica en navegador: `http://localhost:8082/api/productos/precio-max/2000`.
2. **App Android — Retrofit + Repository + ViewModel + UI:**
   - En [`ProductoApiService.kt`](../app/src/main/java/com/example/multitienda/data/remote/ProductoApiService.kt):
     ```kotlin
     @GET("api/productos/precio-max/{max}")
     suspend fun listarHastaPrecio(@Path("max") max: Double): List<ProductoRemoteDto>
     ```
   - En [`ProductoRepository.kt`](../app/src/main/java/com/example/multitienda/data/repository/ProductoRepository.kt): agrega `suspend fun obtenerHastaPrecio(max: Double)` dentro de `try-catch` (con fallback a `productoDAO` en Room si falla red).
   - En [`ProductoViewModel.kt`](../app/src/main/java/com/example/multitienda/viewmodel/ProductoViewModel.kt): agrega la misma validación en frontend y llama al repositorio.
   - En la pantalla: muestra el resultado o el mensaje de error en vivo.

#### Ejemplo B: Si piden agregar una **nueva columna** persistida en Room + Microservicio
Sigue este orden exacto (5 pasos, 3 minutos):
1. **Microservicio JPA (`Producto.java`):** agrega `@Column private String proveedor = "";` + getter/setter. Reinicia el microservicio (H2 actualiza la tabla automáticamente con `ddl-auto=update`).
2. **DTO Retrofit (`ProductoApiService.kt`):** agrega `val proveedor: String = ""` al DTO y al mapper `.toLocal()` / `.toRemote()`.
3. **Entidad Room (`modelo/Producto.kt`):** agrega `val proveedor: String = ""` y sube `version = 8` en `AppDatabase.kt` (agregando `MIGRACION_7_8` con `ALTER TABLE productos ADD COLUMN proveedor TEXT NOT NULL DEFAULT ''`).
4. **Estado y ViewModel (`ProductoFormModel.kt` + `ProductoViewModel.kt`):** agrega `proveedor`, `onProveedorChange` y pásalo al crear/editar `Producto`.
5. **UI (`ProductoFormulario.kt` / `DetalleProductoScreen.kt`):** agrega el `CustomTextField` y muéstralo en la ficha del producto.

> **Tip de oro para la defensa:** si estás trabajando en vivo en el laboratorio, usa el **build `debug` con microservicios locales** (`iniciar-microservicios.bat`), porque así puedes editar Spring Boot, reiniciar en 5 segundos y probarlo al instante sin esperar un redeploy de Docker en Render (que demora 2–4 minutos).

---

### Receta 6 (`IE 1.3.1` — 4%): Demostrar manejo de excepciones en vivo
1. Muestra [`modelo/PerfilAcceso.kt`](../app/src/main/java/com/example/multitienda/modelo/PerfilAcceso.kt): explica la clase abstracta, las 4 subclases polimórficas y el `try-catch` en `desdeRol(rol)` que controla roles nulos/desconocidos devolviendo un perfil seguro en vez de crashear.
2. Muestra [`data/repository/ProductoExternoRepository.kt`](../app/src/main/java/com/example/multitienda/data/repository/ProductoExternoRepository.kt): captura explícitamente `HttpException` (`404`, `429`, `5xx`), `IOException` (sin internet/timeout) y `JsonParseException`, devolviendo mensajes claros al usuario en `CrearProductoScreen`.
3. Muestra `GlobalExceptionHandler.java` en cualquiera de los 3 microservicios: captura `IllegalArgumentException`, `ResponseStatusException` (`403`, `404`) y devuelve JSON estructurado con código HTTP correcto.
4. **Demo rápida:** en *Crear Producto*, busca un código inexistente (ej. `0000000000000`) o apaga el Wi-Fi → la app **no se cae** y muestra un aviso controlado permitiendo registro manual.

---

### Receta 7 (`IE 3.2.2` — 15%): Ejecutar y explicar una prueba unitaria en vivo
1. Abre [`AutenticacionMockkTest.kt`](../app/src/test/java/com/example/multitienda/AutenticacionMockkTest.kt) o [`LogicaJunitTest.kt`](../app/src/test/java/com/example/multitienda/LogicaJunitTest.kt) en Android Studio y presiona el botón verde **Run** (o ejecuta en terminal `.\gradlew.bat :app:testDebugUnitTest`).
2. Explica en 30 segundos siguiendo el patrón **Arrange – Act – Assert**:
   - **Propósito:** validar que `LoginViewModel` rechaza contraseñas vacías/incorrectas y cuentas desactivadas, y permite acceso a credenciales válidas configurando el estado correctamente.
   - **Qué se mockea y por qué:** con `mockk<UsuarioRepository>()` y `MainDispatcherRule` aislamos el ViewModel de Retrofit y SQLite para que el test sea rápido (milisegundos), determinista y no dependa de red.
   - **Resultado:** `assertEquals` / `assertTrue` + `coVerify` confirman tanto el estado final (`uiState.value`) como que se invocó exactamente la operación esperada.

---

## 7. Pruebas Unitarias, Cobertura JaCoCo y Firma del APK

### Comandos listos para ejecutar en vivo
```powershell
# 1. Ejecutar las 4 suites Android (12 tests)
.\gradlew.bat :app:testDebugUnitTest

# 2. Generar y verificar reporte JaCoCo (exige >= 80%)
.\gradlew.bat :app:jacocoTestReport
.\gradlew.bat :app:jacocoTestCoverageVerification

# 3. Ejecutar pruebas de integración de los 3 microservicios (17 tests)
Set-Location backend-microservicios\ms-usuarios; .\gradlew.bat test
Set-Location ..\ms-productos; .\mvnw.cmd test
Set-Location ..\ms-movimientos; .\gradlew.bat test

# 4. Compilar APK release firmado (apuntando a Render)
.\gradlew.bat :app:assembleRelease

# 5. Verificar firma digital del APK
apksigner verify --verbose --print-certs apk\multitienda-release-signed.apk
```

### Resultados verificados
- **Android:** **12/12 PASSED** · JaCoCo: **85,32%** instrucciones (`19.854 / 23.269`), **91,14%** líneas (`2.756 / 3.024`), **80,22%** métodos, **94,74%** clases.
- **Backend (MockMvc):** **17/17 PASSED** (`ms-usuarios`: 7 · `ms-productos`: 4 · `ms-movimientos`: 6).
- **APK firmado:** generado con `keytool` (RSA 2048-bit en `app/keystore/multitienda-release.jks`, alias `multitienda-release`), configurado en `signingConfigs.release` de `app/build.gradle.kts`, verificado con `APK Signature Scheme v2: true`.

---

## 8. Banco de Preguntas de Defensa y Respuestas Modelo

1. **¿Por qué eligieron MVVM + Repository en vez de llamar a Room o Retrofit desde los Composables?**
   > Porque desacopla la interfaz del origen de datos y sobrevive a cambios de configuración (como rotaciones). Los Composables solo pintan estado y envían eventos; los ViewModels contienen las validaciones y `StateFlow`; y los Repositories implementan *Offline-First* combinando Room y Retrofit sin que la UI sepa de dónde vino el dato.
2. **¿Cómo garantizan que el stock de una sucursal no altere a las demás?**
   > Normalizamos el modelo en `productos`, `branches` y `branch_inventory` con clave única compuesta `UNIQUE(productoId, sucursalId)`. Cada ajuste apunta solo a ese par y las transferencias usan `@Transactional` en Spring Boot.
3. **¿Cómo funciona la seguridad si alguien intenta llamar al backend directo con Postman?**
   > Hay doble barrera: Android restringe navegación/botones mediante `PerfilAcceso`, y además `RetrofitClient` envía `X-User-Role` y `X-User-Email` en los headers; los controladores Spring Boot validan ese rol y devuelven `HTTP 403 Forbidden` a perfiles no autorizados.
4. **¿Qué pasa si se cae internet en la bodega?**
   > Gracias al patrón **Offline-First**, toda operación persiste primero en Room (SQLite local) y luego intenta sincronizar con Retrofit dentro de un `try-catch`. La app nunca se cae ni pierde datos locales.
5. **¿Por qué existen dos builds (`debug` y `release`)?**
   > Para no tocar URLs a mano: `debug` apunta a los microservicios locales (`10.0.2.2` en emulador o `127.0.0.1` con `adb reverse`) con timeouts cortos (3–5 s) y logs HTTP activos; `release` (el APK firmado) apunta por HTTPS a Render con timeouts largos (30–60 s) para absorber el *cold start* y logs apagados por seguridad.
6. **¿Por qué en Render usan H2 en memoria y qué implica?**
   > En Render corre el perfil `SPRING_PROFILES_ACTIVE=render` con H2 en memoria para funcionar liviano dentro del plan gratuito, sembrando datos demo automáticamente al iniciar el contenedor y deshabilitando la consola H2 por seguridad. Si la instancia duerme y reinicia, vuelve a levantar con los datos base; para producción real se cambiaría solo la URL del datasource a PostgreSQL.
7. **¿Por qué usan dos APIs externas y en qué se diferencian de sus microservicios?**
   > Nuestros 3 microservicios propios manejan la lógica privada y persistencia CRUD del negocio; **Open Food Facts v2** y **Mindicador.cl** son APIs públicas externas de solo lectura (`GET`) con clientes Retrofit independientes que enriquecen el alta de productos y el Dashboard BI sin frenar la app si fallan.
8. **¿Por qué NO autocompletan la categoría desde Open Food Facts?**
   > Porque Open Food Facts trae categorías heterogéneas en distintos idiomas que contaminarían nuestros filtros y reportes BI. Autocompletamos código, nombre, marca y foto frontal, pero exigimos elegir una categoría interna administrada en BexAi.
9. **¿Cómo manejan los permisos de recursos nativos de forma segura?**
   > Declaramos `CAMERA` y `VIBRATE` en `AndroidManifest.xml`. Para cámara solicitamos el permiso en tiempo de ejecución (`ActivityResultContracts.RequestPermission`); si el usuario lo rechaza, mostramos un mensaje claro y ofrecemos la pantalla de **Entrada Manual** para no bloquear el flujo. Para fotos usamos `FileProvider` y almacenamiento privado (`filesDir/product_images`), sin requerir permisos invasivos de almacenamiento externo.
10. **¿Cómo resolvieron que el teclado tape los campos en formularios largos?**
    > Habilitamos `adjustResize` en el Manifest, aplicamos `imePadding()` + `verticalScroll()` en los formularios, e integramos `BringIntoViewRequester` + `ImeAction.Next`/`Done` dentro de `CustomTextField`.
11. **¿Qué animaciones funcionales implementaron y por qué?**
    > Transiciones `slideInHorizontally + fadeIn` en `AppNavigation`, `AnimatedVisibility` para mostrar/ocultar secciones y errores sin saltos bruscos, y `CircularProgressIndicator` dentro de `BotonAccion` para dar feedback inmediato mientras guarda o consulta red.
12. **¿Cómo se implementa el borrado seguro de usuarios y categorías?**
    > En usuarios aplicamos **soft delete** (`activo = false`) para no perder la auditoría histórica de sus movimientos y bloqueamos eliminar la sesión actual o al último Admin. En categorías, renombrar actualiza los productos en cascada y eliminar reasigna sus productos a *"Sin categoría"*.
13. **¿Qué excluye y qué mide el 85,32% de JaCoCo?**
    > Mide la lógica de negocio real (`viewmodel/`, `data/repository/`, `PerfilAcceso`, `ProductoFormModel`, `CurrencyExchangeProvider`), excluyendo clases generadas por Android/Room/Compose (`R`, `BuildConfig`, `*ComposableSingletons*`), superando el 80% exigido tanto en instrucciones (85,32%) como en líneas (91,14%).
14. **¿Por qué Android exige firmar el APK (`IE 3.3.1`)?**
    > Porque Android bloquea la instalación de paquetes sin firma digital; el certificado dentro del `.jks` garantiza autoría del desarrollador, integridad del APK (detecta alteraciones) y permite futuras actualizaciones seguras.
15. **¿Cómo trabajaron en equipo con GitHub y Trello (`IE 3.3.2`)?**
    > Dividimos el trabajo por módulos/ramas de funcionalidad (`feat/...`), registramos tareas y criterios de aceptación en tarjetas de Trello e integramos cambios mediante Pull Requests con pruebas pasando antes de fusionar a la rama principal.

---

## 9. Checklist de los 15 Minutos de Defensa

### 5 minutos antes de pasar adelante
- [ ] **Microservicios locales levantados** con `.\backend-microservicios\iniciar-microservicios.bat` (puertos `8081`, `8082`, `8083` respondiendo) — **esencial para modificaciones en vivo rápidas (`IE 3.1.4`)**.
- [ ] **Render despierto** (abrir `/api/usuarios`, `/api/productos`, `/api/movimientos` en pestañas del navegador + panel **Overview**).
- [ ] **Android Studio abierto**, proyecto sincronizado y **compilando sin errores** en emulador o celular por USB.
- [ ] **Pestañas listas en navegador:** GitHub (tus commits/ramas), Trello (tus tarjetas) y Render.
- [ ] **Hoja y lápiz a mano** (permitido por la rúbrica para anotar los pasos antes de codificar una modificación en vivo).

### Secuencia recomendada si te toca defender solo (15 min máx.)
1. **Min 0–2:** App corriendo + arquitectura (`MVVM + Repository Offline-First` + 3 microservicios + Render).
2. **Min 2–4:** Recorrido visual + formularios validados + recursos nativos (Cámara/Escáner/Foto 1:1 + Háptica) + APIs externas.
3. **Min 4–6:** Explicación de Room (`AppDatabase`, `BranchInventoryDAO`), microservicios (`Controller/Service/Repository`) y seguridad `403`.
4. **Min 6–11:** **Modificaciones en tiempo real** pedidas por el docente (`IE 3.1.3` y `IE 3.1.4` — ¡el mayor peso!).
5. **Min 11–13:** Ejecutar prueba unitaria en vivo (`IE 3.2.2`) + explicar mocks y JaCoCo.
6. **Min 13–15:** Mostrar APK firmado (`IE 3.3.1`) + evidencia individual en GitHub y Trello (`IE 3.3.2`).
