# Guía de Estudio y Defensa Técnica — MultiTienda BexAI (`DSY1105`)

> **Objetivo:** Dominar en detalle cómo funciona **MultiTienda BexAI**, su arquitectura, tecnologías, base de datos multisucursal, microservicios, APIs externas, pruebas unitarias y responder con seguridad cualquier pregunta o modificación en vivo durante la defensa individual (15 minutos).

---

## 1. ¿Qué es MultiTienda BexAI? (Explicación en 30 segundos)

**MultiTienda BexAI** es una aplicación móvil Android nativa para gestionar el inventario de una cadena comercial con múltiples tiendas y bodegas (*Bodega Pudahuel Central*, *Sucursal Santiago Centro*, *Tienda Providencia* y *Bodega Logística Sur*).

- **Problema que resuelve:** Reemplaza planillas aisladas y controles manuales que provocan descuadres de stock, duplicidad de productos, falta de trazabilidad y mezcla de existencias entre sucursales.
- **Cómo lo resuelve:**
  1. **Inventario independiente por sucursal (`Product` · `Branch` · `BranchInventory`):** el catálogo de productos es compartido, pero cada sucursal mantiene su propio stock actual y stock mínimo sin alterar a las demás.
  2. **Control estricto de 4 roles (POO polimórfico + validación en backend):** Operador, Encargado de Bodega, Administrador y Gerencial.
  3. **Arquitectura Offline-First:** persiste primero en **Room 3 (SQLite)** y sincroniza con **3 microservicios propios en Spring Boot** mediante **Retrofit 2**.
  4. **Recursos nativos + APIs externas públicas:** escaneo de códigos de barras (`CameraX + ML Kit`), fotografías 1:1 (`Cámara + FileProvider + Galería`), vibración háptica (`VibratorManager`), autocompletado con **Open Food Facts API v2** y dólar observado con **Mindicador.cl**.
  5. **Calidad y distribución:** 12 tests Android (4 suites, **85,32%** instrucciones / **91,14%** líneas en JaCoCo), 17 tests en backend y **APK release firmado** listo para instalar.

---

## 2. Los 4 Roles, Permisos y Credenciales de Prueba

Resueltos por polimorfismo en [`modelo/PerfilAcceso.kt`](../app/src/main/java/com/example/multitienda/modelo/PerfilAcceso.kt) y reforzados en backend mediante encabezados HTTP `X-User-Role` y `X-User-Email` inyectados por `RetrofitClient`:

| Rol | Correo | Clave | Qué puede hacer | Qué tiene bloqueado |
| :--- | :--- | :---: | :--- | :--- |
| **Operador de Terreno** (`PerfilOperador`) | `test1@bexai.cl` | `1234` | Seleccionar sucursal activa, escanear códigos, consultar stock de su sucursal, ver alertas de reposición y **enviar solicitudes** de movimiento/reposición a Bodega. | **No** puede modificar stock directamente (ni en Android ni en backend -> `403 Forbidden`), ni administrar catálogo/usuarios. |
| **Encargado de Bodega** (`PerfilBodega`) | `test2@bexai.cl` | `1234` | Seleccionar sucursal activa, revisar y **acreditar/modificar/rechazar** solicitudes de Operadores, **modificar stock directo** y stock mínimo de su sucursal, **transferir entre sucursales** y controlar diferencias. | **No** envía solicitudes a bodega ni crea/elimina usuarios o tiendas. |
| **Administrador** (`PerfilAdmin`) | `test4@bexai.cl` / `admin@bexai.cl` | `1234` | Alcance global multi-tienda: gestionar usuarios (con soft delete y protección de rol propio), categorías y tiendas; crear/editar/eliminar productos y fotografías 1:1; consultar stock con filtro de sucursal y **modificar stock directo** o transferir. | **No** envía solicitudes a bodega, no puede cambiar su propio rol ni auto-eliminarse ni borrar al último Admin. |
| **Gerencial** (`PerfilGerencial`) | `test3@bexai.cl` | `1234` | Alcance global solo lectura: **Dashboard Business Intelligence** (6 KPIs reales, comparativa por sucursal, distribución por categoría, tendencia diaria en `Canvas`, rankings y filtros) y **Exportación CSV** consolidada. | **No** modifica stock, catálogo ni usuarios. |

---

## 3. Arquitectura y Estructura del Proyecto

### Patrón arquitectónico: **MVVM + Repository (Offline-First) + Single-Activity**

```text
[ Screens / Composables ]  (UI declarativa Material 3, sin lógica de negocio)
            │ observa StateFlow / envía eventos
            ▼
[ ViewModels ]             (Validaciones, reglas de negocio, estado reactivo StateFlow)
            │ llama funciones suspend / Flow
            ▼
[ Repositories ]           (Estrategia Offline-First: coordina Room + Retrofit)
       ┌────┴────┐
       ▼         ▼
[ Room 3 ]   [ Retrofit 2 + OkHttp 4 ]
(SQLite v7)     ├── MS-1 ms-usuarios    (8081 / Render)
                ├── MS-2 ms-productos   (8082 / Render)
                ├── MS-3 ms-movimientos (8083 / Render)
                ├── Open Food Facts v2  (API externa pública)
                └── Mindicador.cl       (API externa pública)
```

### Organización de paquetes

```text
app/src/main/java/com/example/multitienda/
├── MainActivity.kt               # Single-Activity + enableEdgeToEdge + SnackbarHost global + háptica
├── modelo/                       # Entidades Room y modelos de dominio
│   ├── PerfilAcceso.kt           # POO: clase abstracta + 4 subclases polimórficas + try-catch
│   ├── Producto.kt               # Catálogo compartido (codigoBarras, nombre, marca, categoria, precio, imagenUrl)
│   ├── Branch.kt                 # Sucursales oficiales (T-01..T-04)
│   ├── BranchInventory.kt        # Existencias independientes UNIQUE(productoId, sucursalId)
│   ├── Categoria.kt              # Categorías internas persistentes de BexAi
│   ├── Movimiento.kt             # Auditoría completa (stockAnterior, stockNuevo, diferencia, responsable, motivo, sucursalId)
│   ├── Usuario.kt                # Cuentas con soft delete (activo)
│   └── ProductoFormModel.kt      # Estado de formulario de producto con errores por campo
├── data/
│   ├── local/                    # AppDatabase (Room v7 + migraciones 2->3->4->5->6->7) y 6 DAOs
│   ├── remote/                   # RetrofitClient + 6 ApiService (3 MS + Categorías + Inventario + 2 APIs externas)
│   └── repository/               # Producto, InventarioSucursal, Categoria, Movimiento, Usuario, Tienda, ProductoExterno
├── viewmodel/                    # 11 ViewModels desacoplados con StateFlow
├── util/                         # BexFeedbackBus, HapticFeedbackHelper, ProductoImageManager
└── ui/
    ├── theme/                    # Color.kt, Theme.kt, Type.kt, DesignTokens.kt (Material 3)
    ├── components/               # BexUiComponents, CustomTextField, BotonAccion, ProductoCard, ProductoFormulario, ProductoImagen
    ├── navigation/               # AppRoutes, AppNavigation, InventarioNavigation
    └── screens/                  # auth/, home/, inventario/, operador/, admin/, gerencial/, scanner/
```

---

## 4. Tecnologías y Para Qué Sirve Cada Una

### Frontend móvil (Android)
| Tecnología | Rol en la app |
| :--- | :--- |
| **Kotlin `2.2.10` + Coroutines / Flow** | Lenguaje principal, *Null Safety*, operaciones asíncronas en `viewModelScope` y flujos reactivos `StateFlow` / `Flow`. |
| **Jetpack Compose + Material 3** | Interfaz declarativa sin XML de layouts, paleta corporativa fija (`dynamicColor = false`), `ExposedDropdownMenuBox`, `Canvas` para gráficos BI y animaciones (`AnimatedVisibility`, transiciones `NavHost`). |
| **Navigation Compose `2.8.4`** | Navegación *Single-Activity* con transiciones suaves (`slide + fade`), rutas tipadas y guardias de autorización por rol. |
| **Room 3 (`3.0.3`) + KSP** | Persistencia SQLite local `"base_productos"` (versión `7`) con 6 tablas, claves foráneas, índices únicos y migraciones reales incrementales (`MIGRACION_2_3` hasta `MIGRACION_6_7`). |
| **Retrofit `2.11.0` + OkHttp `4.12.0` + Gson** | Consumo REST de los 3 microservicios propios y las 2 APIs externas. Incluye interceptor de sesión (`X-User-Role`, `X-User-Email`), subida `Multipart` de fotos y cambio automático `debug` (local) vs `release` (Render). |
| **CameraX + Google ML Kit** | Escaneo en tiempo real de códigos de barras (`EAN-13`, `CODE-128`, `QR`) con control de linterna/flash y respaldo manual. |
| **FileProvider + BitmapFactory + LruCache** | Captura de fotos con cámara (`TakePicture`), selección de galería (`GetContent`), compresión JPEG a máx. `1024px` en almacenamiento privado (`filesDir/product_images`) y caché en memoria para scroll fluido 1:1. |
| **Vibrator / VibratorManager** | Respuesta háptica diferenciada (éxito / alerta / error) compatible desde Android 7 (API 24) hasta Android 15+. |

### Backend (Spring Boot + Docker / Render)
| Microservicio | Puerto | Tablas JPA (H2) | Responsabilidad |
| :--- | :---: | :--- | :--- |
| **`ms-usuarios`** (Gradle) | `8081` | `usuarios`, `tiendas` | Login, registro, recuperación de clave, edición de perfil propio (`/mi-perfil/{id}`), soft delete y habilitación/suspensión de sucursales. |
| **`ms-productos`** (Maven) | `8082` | `productos`, `branches`, `branch_inventory`, `categorias` | Catálogo maestro, categorías con renombrado en cascada y reasignación segura, almacenamiento/descarga de fotografías (`/api/productos/imagenes`), existencias independientes por sucursal y transferencias atómicas (`@Transactional`). |
| **`ms-movimientos`** (Gradle) | `8083` | `movimientos`, `producto_alerta` | Registro de movimientos con auditoría completa, aprobación/rechazo de solicitudes (`PATCH /{id}/estado`) y alertas de quiebre. |

---

## 5. Modelo de Datos Multisucursal y Estrategia Offline-First

### Por qué se normalizó en 3 tablas (`Product`, `Branch`, `BranchInventory`)
Anteriormente, el stock vivía en la tabla `productos`, lo que hacía que todas las sucursales compartieran la misma cantidad. Con el modelo actual:
- **`productos` (`Product`):** guarda datos compartidos del artículo (`id`, `codigoBarras`, `nombre`, `marca`, `categoria`, `precio`, `imagenUrl`).
- **`branches` (`Branch`):** guarda las sucursales (`T-01`..`T-04`) con estado `habilitada`.
- **`branch_inventory` (`BranchInventory`):** relaciona `productoId` + `sucursalId` con **restricción única `UNIQUE(productoId, sucursalId)`**, almacenando `stockActual`, `stockMinimo` y `fechaActualizacion`.
  - Un producto puede existir en el catálogo general sin tener existencias en todas las sucursales.
  - Modificar stock en `T-01` **nunca** altera `T-02` ni `T-03`.
  - La migración `MIGRACION_6_7` (Room) y `BranchInventoryMigrationConfig` (`ms-productos`) reconcilian productos heredados creando **exactamente 1 fila** en su sucursal original, sin duplicar productos ni inventar stock para las demás sucursales.

### Cómo opera el patrón Offline-First
1. Toda escritura se guarda **primero en Room**, por lo que la UI responde instantáneamente incluso si el backend está apagado o sin red.
2. Inmediatamente se intenta sincronizar contra el microservicio vía Retrofit dentro de un `try-catch`. Si falla la red, el dato permanece consistente en Room sin crashear la app.
3. En `debug`, `RetrofitClient` detecta automáticamente emulador (`10.0.2.2`) vs celular USB (`127.0.0.1` con `adb reverse`); en `release`, apunta a las URLs HTTPS de Render compiladas en `BuildConfig`.

---

## 6. Flujos Clave de la Aplicación

1. **Inicio de sesión y sesión HTTP:** `LoginViewModel` valida correo/clave contra `UsuarioRepository` (backend `ms-usuarios` -> fallback Room), bloquea cuentas desactivadas (`403` / `activo = false`), guarda `rol` y `email` en `RetrofitClient.configurarSesion(...)` y navega al `MenuPrincipalScreen` adaptativo según `PerfilAcceso`.
2. **Consultar Stock Disponible (`CatalogoProductosScreen`):**
   - **Operador / Bodega:** ven exclusivamente el inventario de su **sucursal activa** (`inventarioPorSucursal(sucursalId)`).
   - **Administrador:** ve todas las sucursales con chips de filtro por sucursal y la sucursal visible en cada tarjeta.
   - **Al tocar un producto:** Operador va a *Solicitar Movimiento* (`FormularioAjusteScreen`); Encargado de Bodega y Administrador van directo a *Modificar Stock* (`ModificarStockScreen`) de esa sucursal específica.
3. **Modificar Stock, Auditoría y Transferencias (`ModificarStockScreen`):**
   - Muestra *Producto seleccionado*, *Ajuste de existencias* (Stock exacto / Sumar / Restar, Stock mínimo por sucursal y Motivo obligatorio con chips rápidos) y *Guardar Nuevo Stock* con diálogo de confirmación.
   - Actualiza exclusivamente `BranchInventory(productoId, sucursalId)` y registra en `movimientos` (y `ms-movimientos`): producto, stock anterior, stock nuevo, diferencia, usuario responsable, fecha/hora, sucursal y motivo.
   - Permite **Transferir a otra sucursal**, descontando en origen, sumando en destino y generando ambos movimientos auditados.
4. **Registro de Producto con Escáner + Open Food Facts + Fotografía 1:1 (`CrearProductoScreen`):**
   - Al escanear (o consultar) un código de barras, primero verifica duplicados en Room (`DuplicadoLocal` impide sobrescribir productos existentes).
   - Si no existe, `ProductoExternoRepository` consulta `https://world.openfoodfacts.org/api/v2/product/{barcode}.json` con `User-Agent` propio.
   - Autocompleta **solo** código, nombre, marca y fotografía frontal (`image_front_url` / `selected_images`).
   - El usuario completa manualmente **Categoría interna BexAi** (desplegable), **Sucursal**, **Precio**, **Stock inicial** y **Stock mínimo**, y puede tomar/reemplazar/eliminar la fotografía 1:1.
5. **Dashboard Gerencial BI y Reportes CSV (`DashboardGerencialScreen` / `ExportarReportesScreen`):**
   - Consolida todos los registros de `branch_inventory` en tiempo real sin perder el desglose por sucursal (6 KPIs, valorización CLP, disponibilidad operativa %, distribución por categoría, tendencia diaria en `Canvas`, rankings y filtros por sucursal/categoría/período).
   - Exporta archivos `.csv` reales con BOM UTF-8 (compatible con Excel `;` o estándar `,`) y opción de compartir vía `Intent.ACTION_SEND`.

---

## 7. Mapa Rápido: "¿Dónde está cada cosa?" (Para la defensa)

| Pregunta del docente | Archivo exacto | Qué mostrar |
| :--- | :--- | :--- |
| **POO, herencia, polimorfismo y excepciones (IE 1.3.1)** | `modelo/PerfilAcceso.kt` | Clase abstracta `PerfilAcceso`, 4 subclases (`PerfilOperador`, `PerfilBodega`, `PerfilAdmin`, `PerfilGerencial`) y `try-catch` en `desdeRol()`. |
| **Manejo de excepciones HTTP / JSON / red (IE 1.3.1)** | `data/repository/ProductoExternoRepository.kt` y `GlobalExceptionHandler.java` | Manejo de 404, 429, 5xx, `IOException`, `JsonParseException` en Android y respuestas JSON estructuradas en los 3 microservicios. |
| **Base de datos local Room (IE 2.3.1)** | `data/local/AppDatabase.kt`, `BranchInventoryDAO.kt` | BD `"base_productos"` v7, 6 entidades, índice `UNIQUE(productoId, sucursalId)` y migración `MIGRACION_6_7`. |
| **Recurso nativo 1: Cámara + ML Kit + Fotos (IE 2.4.1 / 2.4.2)** | `ui/screens/scanner/ScannerScreen.kt`, `ui/components/ProductoImagen.kt`, `util/ProductoImageManager.kt`, `AndroidManifest.xml`, `res/xml/file_paths.xml` | Permiso `CAMERA`, `CameraX`, `BarcodeScanning`, `FileProvider`, `TakePicture`, `GetContent` y recorte 1:1. |
| **Recurso nativo 2: Háptica (IE 2.4.1 / 2.4.2)** | `util/HapticFeedbackHelper.kt` | Permiso `VIBRATE`, `VibratorManager` (API 31+) y `Vibrator` legacy con patrones diferenciados. |
| **Diseño Material 3 y animaciones (IE 3.1.1)** | `ui/theme/Color.kt`, `DesignTokens.kt`, `ui/components/BotonAccion.kt`, `ui/navigation/AppNavigation.kt` | Paleta propia (`dynamicColor = false`), `AnimatedVisibility`, transiciones `slideInHorizontally + fadeIn`, `imePadding` + `BringIntoViewRequester`. |
| **Validaciones fuera de UI (IE 3.1.1 / 3.1.3)** | `viewmodel/ProductoViewModel.kt`, `LoginViewModel.kt`, `AdminCategoriasViewModel.kt` | Validaciones por campo actualizando `StateFlow` y pintando error en `CustomTextField`. |
| **Microservicios y Retrofit (IE 3.1.2)** | `data/remote/RetrofitClient.kt`, `InventarioSucursalApiService.kt`, `InventarioSucursalController.java` | Endpoints `GET/POST/PUT/PATCH/DELETE`, headers `X-User-Role`/`X-User-Email` y modo `debug`/`release`. |
| **APIs externas públicas** | `data/remote/OpenFoodFactsApiService.kt`, `ExternalCurrencyApiService.kt` | Clientes Retrofit independientes de los microservicios propios. |
| **Pruebas unitarias y JaCoCo (IE 3.2.1 / 3.2.2)** | `app/src/test/java/com/example/multitienda/` y `app/build.gradle.kts` | 4 suites (12 tests) + reporte JaCoCo (85,32% instrucciones / 91,14% líneas). |
| **Firma digital y APK (IE 3.3.1)** | `app/keystore/multitienda-release.jks`, `app/build.gradle.kts`, `apk/multitienda-release-signed.apk` | Bloque `signingConfigs.release` y verificación con `apksigner`. |

---

## 8. Pruebas Unitarias y Cobertura JaCoCo (IE 3.2.1 y IE 3.2.2)

### Las 4 suites de Android (12 tests · 100% aprobados)
1. **[`LogicaJunitTest.kt`](../app/src/test/java/com/example/multitienda/LogicaJunitTest.kt) (3 tests · JUnit 4 puro):** polimorfismo y matriz de permisos de los 4 roles, métricas del dashboard, conversión CLP/USD y validación de reposición.
2. **[`AutenticacionMockkTest.kt`](../app/src/test/java/com/example/multitienda/AutenticacionMockkTest.kt) (3 tests · MockK + Coroutines Test):** login (éxito, clave incorrecta, usuario inexistente, cuenta desactivada), registro y validaciones de estado.
3. **[`InventarioCoberturaTest.kt`](../app/src/test/java/com/example/multitienda/InventarioCoberturaTest.kt) (3 tests · 50 escenarios consolidados · MockK + Coroutines):** catálogo, inventario independiente por sucursal (`BranchInventory`), transferencias, auditoría, categorías CRUD, usuarios, Open Food Facts (encontrado/sin foto/404/429/duplicado), Mindicador, subida de fotos y Dashboard BI.
4. **[`ProductoFormularioComposeTest.kt`](../app/src/test/java/com/example/multitienda/ProductoFormularioComposeTest.kt) (3 tests · Compose UI + Robolectric):** renderizado de campos, desplegable de categorías, mensajes de error, estado de carga y callbacks sin emulador.

### Cobertura JaCoCo verificada
- **Instrucciones:** **85,32%** (`19.854 / 23.269`)
- **Líneas:** **91,14%** (`2.756 / 3.024`)
- **Métodos:** **80,22%** (`519 / 647`)
- **Clases:** **94,74%** (`108 / 114`)
- **Backend (Spring MockMvc):** **17/17 tests aprobados** (`ms-usuarios`: 7 · `ms-productos`: 4 · `ms-movimientos`: 6).

### Qué responder si preguntan *"¿Qué se mockea y por qué?"*
> *"Mockeamos los DAOs, `ApiService` y `Application` con **MockK** para aislar la lógica de los ViewModels y Repositories sin depender de una red activa ni de SQLite real. Así las pruebas corren en segundos en la JVM, son deterministas (`StandardTestDispatcher` / `UnconfinedTestDispatcher`) y validan reglas críticas como no permitir stock negativo, no sobrescribir duplicados ni alterar otras sucursales."*

---

## 9. Firma Digital y Generación del APK (IE 3.3.1)

1. **Creación del Keystore (`.jks`):** generado con `keytool` usando algoritmo RSA 2048-bit (`app/keystore/multitienda-release.jks`, alias `multitienda-release`, DN `CN=BexAI MultiTienda, OU=DSY1105, O=DuocUC, L=Santiago, ST=RM, C=CL`).
2. **Configuración en Gradle ([`app/build.gradle.kts`](../app/build.gradle.kts)):** bloque `signingConfigs.create("release")` asociado a `buildTypes.release`.
3. **Generación del ejecutable:** `.\gradlew.bat :app:assembleRelease` produce `app-release.apk`, copiado a [`apk/multitienda-release-signed.apk`](../apk/multitienda-release-signed.apk).
4. **Verificación criptográfica:** `apksigner verify --verbose --print-certs apk/multitienda-release-signed.apk` confirma `APK Signature Scheme v2: true`.
5. **Por qué es obligatorio:** Android rechaza instalar APKs sin firma digital; además, la firma garantiza autenticidad del desarrollador e integridad del paquete en distribución real y futuras actualizaciones.

---

## 10. Preguntas Frecuentes de la Defensa (y Respuestas Modelo)

1. **¿Por qué eligieron MVVM + Repository en vez de llamar a Room o Retrofit directo desde las pantallas?**
   > Porque desacopla la interfaz (Jetpack Compose) de la lógica de negocio y del origen de datos. Los Composables solo observan `StateFlow` y emiten eventos; los ViewModels validan y mantienen estado ante rotaciones; y los Repositories deciden cómo combinar Room y Retrofit (*Offline-First*) sin que la UI sepa si el dato vino de SQLite o del microservicio.
2. **¿Cómo garantizan que modificar el stock en una sucursal no cambie las existencias de otra?**
   > Separamos el catálogo general (`productos`) del inventario por sucursal (`branch_inventory`) con una restricción única `UNIQUE(productoId, sucursalId)`. Tanto `ModificarStockScreen` como `PUT /api/inventario/sucursal/{branchId}/producto/{productoId}` operan exclusivamente sobre ese par `(productoId, sucursalId)` y las transferencias usan `@Transactional` en backend.
3. **¿Qué pasa si un Operador intenta llamar al endpoint de modificar stock con Postman o manipulando la app?**
   > Hay doble barrera: en Android la ruta `MODIFICAR_STOCK` tiene una guardia que verifica `perfil.puedeModificarStockDirecto()` y lo devuelve atrás; y en `ms-productos`, `ProductoController` e `InventarioSucursalController` validan el encabezado `X-User-Role` y responden `403 Forbidden` a Operador y Gerencial.
4. **¿Por qué usan dos APIs externas y en qué se diferencian de sus microservicios propios?**
   > Nuestros 3 microservicios (`ms-usuarios`, `ms-productos`, `ms-movimientos`) manejan la persistencia transaccional y reglas privadas de BexAi (CRUD completo). Open Food Facts y Mindicador.cl son servicios públicos externos de solo lectura (`GET`) con sus propios clientes Retrofit y timeouts independientes para enriquecer el registro de productos y el dashboard sin bloquear la operación local si falla Internet.
5. **¿Por qué no toman automáticamente la categoría de Open Food Facts al registrar un producto?**
   > Porque Open Food Facts trae taxonomías heterogéneas en varios idiomas que ensuciarían nuestro catálogo y reportes BI. Por eso autocompletamos nombre, marca, código y foto frontal, pero exigimos seleccionar manualmente una categoría interna administrada en BexAi.
6. **¿Cómo resolvieron que el teclado tapara los formularios en Android?**
   > Eliminamos el `Scaffold` externo redundante en `MainActivity` para no interferir con los *insets* de `enableEdgeToEdge()`, habilitamos `adjustResize` en el Manifest, aplicamos `imePadding()` + `verticalScroll()` en todos los formularios e integramos `BringIntoViewRequester` e `ImeAction.Next`/`Done` en `CustomTextField`.
7. **¿Cómo manejan las fotografías de productos para que no se pierdan?**
   > Al tomar una foto con cámara (`FileProvider` + `TakePicture`) o elegirla de galería (`GetContent`), `ProductoImageManager` la redimensiona (máx. 1024px), la guarda como JPEG en el almacenamiento privado `filesDir/product_images` y `ProductoRepository` la sube por `Multipart` a `POST /api/productos/imagenes` en `ms-productos`, persistiendo su referencia `imagenUrl`.

---

## 11. Consejos para las Modificaciones en Tiempo Real (IE 3.1.3 y IE 3.1.4 — 32% de la nota)

Durante la defensa el docente suele pedir 1 o 2 cambios en vivo. Ten a mano estos patrones ya existentes en el proyecto:

- **Agregar un campo con validación a un formulario (ej. en `ProductoFormulario` o `RegistroUsuario`):**
  1. Agrega el campo y su `errorCampo: String?` en el `data class` de estado (`ProductoFormModel` o `RegistroUiState`).
  2. Agrega `onCampoChange(valor)` y la validación dentro de `guardar()` / `registrarUsuario()` en el ViewModel.
  3. Agrega un `CustomTextField(...)` conectado al estado en la pantalla y verifica que al ingresar un dato inválido se pinte rojo con su mensaje.
- **Agregar un filtro, badge o botón en una lista (`LazyColumn`):**
  - Usa `BexStatusBadge`, `FilterChip` o `BexCard` (ya listos en `BexUiComponents.kt`) y filtra sobre el estado en `remember(...)` o en el ViewModel.
- **Modificar un campo que impacte Room + Microservicio:**
  1. Agrega la propiedad al `@Entity` de Room (si es prueba rápida en vivo en emulador, recuerda que `fallbackToDestructiveMigration()` recrea la BD al subir `version` en `AppDatabase`, o crea `Migration`).
  2. Agrega el campo al DTO de Retrofit (`*ApiService.kt`) y a la entidad JPA del microservicio (`@Column` + getter/setter), reinicia el microservicio y prueba en vivo.
- **Checklist 5 minutos antes de pasar a defender:**
  - [ ] Microservicios levantados (`iniciar-microservicios.bat` en local, o `Invoke-RestMethod` para despertar Render).
  - [ ] Emulador o celular conectado y app compilando sin errores.
  - [ ] GitHub abierto en tus commits/ramas y Trello abierto en tus tarjetas.
  - [ ] Tener listo el comando `.\gradlew.bat :app:testDebugUnitTest` para demostrar pruebas en vivo (IE 3.2.2).
