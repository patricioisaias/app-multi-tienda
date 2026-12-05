# Guía Completa de Estudio — MultiTienda (Caso BexAI)

> **Asignatura:** `DSY1105` — Desarrollo de Aplicaciones Móviles (Evaluación Final Transversal)  
> **Institución:** Duoc UC — Escuela de Informática y Telecomunicaciones  
> **Integrantes:** Patricio Céspedes · Daniel Aedo · Angelo Ponce  
> **Objetivo de esta guía:** Entender de forma simple y completa **cómo funciona la app por dentro**, qué tecnologías usamos, **cómo interactúan entre sí**, dónde está cada parte clave y cómo explicarlo con seguridad en la defensa.

---

## 1. ¿Qué es MultiTienda (BexAI) en 30 segundos?

**MultiTienda** es una aplicación Android nativa para gestionar el inventario de una cadena comercial con múltiples tiendas y bodegas (*Bodega Pudahuel*, *Sucursal Santiago Centro*, *Tienda Providencia*, *Bodega Logística Sur*).

* **Problema que resuelve:** Reemplaza planillas Excel aisladas y conteos en papel que generan descuadres, códigos mal tipeados y falta de trazabilidad sobre quién modificó el stock.
* **Cómo lo resuelve:**
  1. **Escaneo rápido con cámara** (CameraX + Google ML Kit) y respuesta de vibración háptica.
  2. **4 roles de usuario diferenciados** mediante POO polimórfico (control interno real de inventario).
  3. **Base de datos local Room (SQLite)** para que la app funcione siempre (*Offline-First*), incluso sin servidor encendido.
  4. **3 microservicios propios en Spring Boot** conectados vía **Retrofit** + consumo de una **API externa pública** (`mindicador.cl`) para valorizar stock en CLP y USD.
  5. **Exportación real a CSV** y **APK firmado digitalmente** listo para instalar en cualquier celular Android.

### Credenciales y los 4 Roles de la App

| Nivel | Rol | Correo | Clave | Qué hace (y qué NO puede hacer) |
| :---: | :--- | :--- | :---: | :--- |
| **1** | **Operador de Terreno** | `test1@bexai.cl` | `1234` | Escanea productos, registra entradas/salidas/ajustes y hace conteo físico. *No edita el catálogo maestro ni ve reportes globales.* |
| **2** | **Encargado de Bodega** | `test2@bexai.cl` | `1234` | Crea, edita y elimina productos (CRUD), controla diferencias y declara reposiciones por bajo stock. *No administra tiendas ni ve dashboard gerencial.* |
| **3** | **Auditor de Calidad** | `test4@bexai.cl` | `1234` | Fiscaliza diferencias, revisa el historial completo de movimientos, hace conteos verificadores y exporta informes CSV. *No puede crear/editar/borrar productos (independencia de auditoría).* |
| **4** | **Perfil Gerencial** | `test3@bexai.cl` | `1234` | Opera sobre toda la **red global**: Dashboard KPIs + Dólar Observado, existencias globales, alertas, historial, reportes CSV y habilitación/suspensión de tiendas. *No altera el catálogo maestro.* |

---

## 2. Stack Tecnológico: Qué usamos y para qué sirve cada pieza

### A. App Android (Frontend Móvil)

| Tecnología | Versión | Para qué sirve (en palabras simples) |
| :--- | :---: | :--- |
| **Kotlin** | `2.2.10` | Lenguaje principal de la app. Seguro contra nulos (*Null Safety*) y con soporte nativo para **Corrutinas** (tareas en segundo plano sin congelar la pantalla). |
| **Jetpack Compose + Material 3** | BOM `2026.02.01` | Construye las **26 pantallas** en código Kotlin declarativo (sin archivos XML de layouts) con nuestra paleta corporativa **BexAI** (`dynamicColor = false`). |
| **Navigation Compose** | `2.8.4` | Cambia entre pantallas dentro de una sola Activity (`Single-Activity`) con transiciones suaves (`slide + fade`) y paso de parámetros en la ruta. |
| **ViewModel + StateFlow** | `2.11.0` | Separa la lógica de negocio y validaciones de las pantallas. Cuando cambia un dato en `StateFlow`, la pantalla se redibuja automáticamente. |
| **Room 3 (SQLite) + KSP** | `3.0.3` / `2.3.6` | Base de datos local `"base_productos"` (versión `3`) con 3 tablas: `productos`, `movimientos` y `usuarios`. `KSP` genera el código SQL al compilar. |
| **Retrofit 2 + Gson + OkHttp** | `2.11.0` / `4.12.0` | Cliente HTTP que conecta la app con nuestros 3 microservicios y con la API pública `mindicador.cl`, traduciendo JSON a objetos Kotlin automáticamente. |
| **CameraX + Google ML Kit** | `1.4.0` / `17.3.0` | **Recurso Nativo 1:** Abre la cámara trasera, controla el flash/linterna y lee códigos de barras (`EAN-13`, `CODE-128`, `QR`) en tiempo real. |
| **Vibrator / VibratorManager** | Android API 24+ | **Recurso Nativo 2:** Genera vibración corta al escanear con éxito y doble pulso de alerta ante errores o quiebres de stock. |
| **JUnit 4 + MockK + Robolectric + JaCoCo** | `4.13.2` / `1.13.13` / `4.17` | Permite ejecutar nuestras **12 pruebas** rápidas en JVM sin emulador: lógica pura, ViewModel/Repository con `mockk()`, corrutinas con `runTest` y UI Compose con Robolectric. Cada test agrupa varios escenarios para mantener la cobertura de la lógica. |

### B. Backend Propio (Microservicios)

| Tecnología | Uso en el proyecto |
| :--- | :--- |
| **Spring Boot (Java 17+)** | Framework para crear 3 servidores REST independientes (`ms-usuarios`, `ms-productos`, `ms-movimientos`). |
| **Spring Data JPA + Hibernate** | Mapea entidades Java a tablas relacionales sin escribir SQL manual repetitivo. |
| **Base de Datos H2 (persistente en disco en local)** | Cada microservicio tiene su propia BD SQL independiente (con consola web en `/h2-console`) que conserva datos al reiniciar. En Render se usa el perfil `render` con H2 en memoria. |
| **Script `iniciar-microservicios.bat`** | Levanta los 3 microservicios en 1 clic y configura `adb reverse` para conectar un celular físico por cable USB. |

---

## 3. Arquitectura y Cómo Interactúan las Tecnologías

Nuestra app combina **MVVM** (*Model - View - ViewModel*), **Repository Pattern** y estrategia **Offline-First**.

### Diagrama de Interacción Completa

```mermaid
flowchart TD
    UI["Pantallas Jetpack Compose (View)<br/>26 pantallas • Solo dibujan estado y envían eventos"]
    VM["ViewModels (Lógica y Validaciones)<br/>StateFlow reactivo • Corrutinas viewModelScope"]
    REPO["Repositories (Mediadores Offline-First)<br/>ProductoRepository · UsuarioRepository · MovimientoRepository · TiendaRepository"]
    
    ROOM["Room 3 / SQLite Local<br/>BD 'base_productos' v3<br/>(productos, movimientos, usuarios)"]
    RETRO["RetrofitClient (OkHttp + Gson)<br/>Auto-detección: Emulador 10.0.2.2 / Celular USB 127.0.0.1"]
    
    MS1["ms-usuarios :8081<br/>Auth, Usuarios y Tiendas (H2)"]
    MS2["ms-productos :8082<br/>Catálogo CRUD y Stock (H2)"]
    MS3["ms-movimientos :8083<br/>Historial y Alertas Quiebre (H2)"]
    EXT["API Externa Pública (HTTPS)<br/>mindicador.cl/api/dolar"]

    UI -- "1. Acción del usuario (clic, texto, escaneo)" --> VM
    VM -- "2. Expone StateFlow (UI se redibuja sola)" --> UI
    VM -- "3. Solicita leer o guardar datos" --> REPO
    REPO -- "4. Guarda / Lee inmediato en SQLite" --> ROOM
    REPO -- "5. Sincroniza en segundo plano vía HTTP" --> RETRO
    RETRO --> MS1
    RETRO --> MS2
    RETRO --> MS3
    RETRO --> EXT
```

### Los 4 Conceptos Clave para Explicar esta Arquitectura

1. **MVVM y Flujo Unidireccional de Datos (UDF):**
   * **La pantalla (`View`) nunca guarda ni valida datos sola.** Solo le avisa al `ViewModel` (*"el usuario apretó Guardar"*).
   * **El `ViewModel` valida las reglas de negocio** (ej. *"el precio no puede ser negativo"*, *"la salida no puede superar el stock"*) y actualiza un `MutableStateFlow` privado (`_state`).
   * La pantalla escucha `state.collectAsState()` (solo lectura) y Compose redibuja únicamente los textos o errores que cambiaron.
2. **Patrón Repository (*Offline-First*):**
   * El `ViewModel` no sabe si los datos vienen de SQLite o de Internet; solo habla con el `Repository`.
   * Cuando guardas un producto o registras un movimiento, **primero se guarda en Room** (para que la app sea instantánea y funcione incluso sin conexión) y **en paralelo se envía al microservicio vía Retrofit**. Si el microservicio está apagado, `try/catch` captura el error silenciosamente y la app **nunca se cae**.
   * Al abrir el catálogo o el dashboard, se ejecuta `sincronizarDesdeServidor()` para traer cambios nuevos desde los microservicios hacia Room.
3. **Cómo se conecta la App al PC (Emulador vs Celular Físico):**
   * `RetrofitClient.kt` revisa `Build.FINGERPRINT` y `Build.MODEL` para saber dónde está corriendo:
     * **En Emulador de Android Studio:** Usa `10.0.2.2` (IP especial de Android que apunta al `localhost` del PC).
     * **En Celular Físico por cable USB:** Usa `127.0.0.1` combinado con `adb reverse tcp:8081 tcp:8081` (igual para `8082` y `8083`), que el script `iniciar-microservicios.bat` configura automáticamente.
   * Los timeouts locales son cortos (**3 s** de conexión / **5 s** de lectura) para que si no hay backend levantado, el modo offline responda al instante.
4. **Independencia de la API Externa (`mindicador.cl`):**
   * `ExternalCurrencyApiService` usa un cliente Retrofit separado (`retrofitApiExterna`) con HTTPS hacia `https://mindicador.cl/api/dolar`.
   * `CurrencyExchangeProvider` guarda el valor en caché en memoria (`StateFlow`) y, si el celular no tiene Internet, usa un valor referencial automático (`$950 CLP`) para que las pantallas nunca se bloqueen ni interfieran con los microservicios propios.

---

## 4. Estructura del Proyecto (Mapa de Carpetas)

```text
MultiTienda/
├── apk/
│   └── multitienda-release-signed.apk          # APK final firmado y verificado con apksigner
├── docs/
│   ├── GUIA_ESTUDIO_EQUIPO.md                  # Esta guía completa de estudio
│   ├── PLAN_ENTREGA_FINAL_EFT.md               # Checklist de los 9 indicadores de la rúbrica
│   └── PREGUNTAS_RONDA_TECNICA.md              # Mapa rápido "¿Dónde está X en el código?"
├── backend-microservicios/                     # 3 Microservicios Spring Boot autónomos
│   ├── iniciar-microservicios.bat              # Lanzador 1 clic + adb reverse USB
│   ├── iniciar-microservicios.ps1              # Script PowerShell que levanta los 3 puertos
│   ├── ms-usuarios/                            # Puerto 8081 — Usuarios, Auth y Tiendas (H2)
│   ├── ms-productos/                           # Puerto 8082 — Productos CRUD + GlobalExceptionHandler (H2)
│   └── ms-movimientos/                         # Puerto 8083 — Movimientos y Alertas de Quiebre (H2)
├── app/
│   ├── build.gradle.kts                        # Dependencias, KSP y signingConfigs.release (.jks)
│   ├── keystore/multitienda-release.jks        # Certificado PKCS12 RSA-2048 para firmar el APK
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml             # Permisos: INTERNET, CAMERA, VIBRATE (HTTP solo en debug)
│       │   ├── res/drawable/                   # Ícono corporativo BexAI (ic_launcher_background/foreground)
│       │   └── java/com/example/multitienda/
│       │       ├── MainActivity.kt             # Único punto de entrada (aplica MultiTiendaTheme + AppNavigation)
│       │       ├── modelo/                     # Entidades Room y POO
│       │       │   ├── PerfilAcceso.kt         # Clase abstracta + 4 subclases polimórficas de rol
│       │       │   ├── Producto.kt             # @Entity("productos")
│       │       │   ├── Movimiento.kt           # @Entity("movimientos")
│       │       │   ├── Usuario.kt              # @Entity("usuarios")
│       │       │   └── ProductoFormModel.kt    # Estado y errores del formulario CRUD
│       │       ├── data/
│       │       │   ├── local/                  # AppDatabase (v3), ProductoDAO, MovimientoDAO, UsuarioDAO
│       │       │   ├── remote/                 # RetrofitClient, UsuarioApiService, ProductoApiService,
│       │       │   │                           # MovimientoApiService, ExternalCurrencyApiService
│       │       │   └── repository/             # ProductoRepository, MovimientoRepository,
│       │       │                               # UsuarioRepository, TiendaRepository
│       │       ├── viewmodel/                  # Login, RecuperarPassword, EditarPerfil, Producto,
│       │       │                               # Ajuste, Dashboard, Historial, Reposicion
│       │       ├── util/                       # HapticFeedbackHelper (motor de vibración)
│       │       └── ui/
│       │           ├── theme/                  # Color.kt (Paleta BexAI), Theme.kt, Type.kt
│       │           ├── components/             # BotonAccion, CustomTextField, ProductoCard, ProductoFormulario
│       │           ├── navigation/             # AppRoutes, AppNavigation (transiciones), InventarioNavigation
│       │           └── screens/
│       │               ├── auth/               # Splash, Login, RegistroUsuario, RecuperarPassword
│       │               ├── home/               # MenuPrincipal, SeleccionTienda, PerfilUsuario, EditarPerfil
│       │               ├── scanner/            # Scanner (CameraX+MLKit), EntradaManual, ResultadoScanner
│       │               ├── operador/           # FormularioAjuste, ResumenMovimiento
│       │               ├── inventario/         # Catalogo, Crear, Editar, Detalle, Eliminar, Conteo, Diferencias, Historial
│       │               └── gerencial/          # Dashboard, AlertasQuiebre, DeclararReposicion, AdminTiendas, ExportarReportes
│       └── test/java/com/example/multitienda/  # 12 pruebas en 4 suites (3 por suite)
│           ├── util/MainDispatcherRule.kt      # Regla para testear corrutinas en JVM
│           ├── LogicaJunitTest.kt              # Lógica pura con JUnit
│           ├── AutenticacionMockkTest.kt       # Login/registro con MockK
│           ├── InventarioCoberturaTest.kt      # Repositorios + JaCoCo
│           └── ProductoFormularioComposeTest.kt # UI Compose + Robolectric
└── gradle/libs.versions.toml                   # Catálogo centralizado de versiones
```

---

## 5. Las 9 Partes Clave del Código (Explicadas en Simple)

### 5.1 POO: Abstracción, Herencia, Polimorfismo y Excepciones (`PerfilAcceso.kt`)
* **Archivo:** `modelo/PerfilAcceso.kt`
* **Cómo funciona:**
  * `abstract class PerfilAcceso` define atributos comunes (`codigoRol`, `tituloPuesto`, `nivelAcceso`) y métodos polimórficos (`obtenerTituloSeccionMenu()`, `puedeCrearEditarEliminarProductos()`, `puedeAdministrarTiendas()`, `operaEnRedGlobal()`, etc.).
  * Existen **4 subclases concretas**: `PerfilOperador`, `PerfilBodega`, `PerfilAuditor` y `PerfilGerencial`. Cada una sobrescribe (`override fun`) sus permisos.
  * El método fábrica `PerfilAcceso.desdeRol(rolTexto)` usa `try / catch`: si llega un rol vacío o nulo, lanza y captura `IllegalArgumentException` devolviendo `PerfilOperador` (privilegio mínimo seguro).
* **Dónde se usa:** `MenuPrincipalScreen`, `CatalogoProductosScreen`, `DetalleProductoScreen`, `PerfilUsuarioScreen` y `LoginViewModel`.

### 5.2 Persistencia Local con Room v3 (`data/local/`)
* **Archivo principal:** `data/local/AppDatabase.kt`
* **Base de datos:** `"base_productos"` (versión `3`), implementada con patrón **Singleton** (`@Volatile` + `synchronized`) para mantener una única conexión SQLite abierta.
* **3 Tablas (`@Entity`):**
  1. `productos`: id autogenerado, código de barras, nombre, categoría, precio, stock y stock mínimo.
  2. `movimientos`: id, código de barras, tipo (`Entrada`, `Salida`, `Conteo`, `Entrada / Reposición`), cantidad, motivo, tienda y `fechaMillis`.
  3. `usuarios`: `email` (Primary Key), nombre, puesto, rol y password.
* **Migración `2 → 3` (`MIGRACION_2_3`):** Crea la tabla `usuarios` sin borrar los productos ni movimientos que el usuario ya tenía guardados.
* **Consultas Reactivas (`Flow`):** Los DAOs devuelven `Flow<List<...>>`. Apenas se inserta o edita un registro, Room avisa automáticamente a los ViewModels y todas las pantallas (Catálogo, Dashboard, Alertas, Historial) se actualizan solas.

### 5.3 Navegación `Single-Activity` y Transiciones (`ui/navigation/`)
* **Archivos:** `MainActivity.kt`, `AppRoutes.kt`, `AppNavigation.kt`, `InventarioNavigation.kt`.
* **Cómo funciona:**
  * Toda la app corre dentro de una sola `MainActivity` que envuelve `AppNavigation()` dentro de `MultiTiendaTheme`.
  * `AppNavigation` mantiene el estado de sesión (`usuarioActual`, `rolActual`, `tiendaActual`) con `rememberSaveable` para sobrevivir a rotaciones de pantalla.
  * El `NavHost` aplica **transiciones suaves globales** (`slideInHorizontally + fadeIn` al entrar y `slideOutHorizontally + fadeOut` al volver).
  * Al **Cerrar Sesión**, se ejecuta `popUpTo(0) { inclusive = true }` para vaciar el historial y evitar que el botón "Atrás" regrese a la sesión cerrada.
  * Usamos `Uri.encode()` / `Uri.decode()` cuando un parámetro de ruta puede llevar espacios o barras (como `"Ajuste / Conteo"`).

### 5.4 Dos Recursos Nativos Integrados en la UI
1. **Cámara y Linterna/Flash (`ScannerScreen.kt`):**
   * Solicita `android.permission.CAMERA` en tiempo de ejecución (`ActivityResultContracts.RequestPermission`).
   * Usa **CameraX** (`ProcessCameraProvider` + `PreviewView`) para mostrar la cámara en vivo y controlar la linterna (`cameraControl.enableTorch(...)`).
   * Analiza cada fotograma con **Google ML Kit** (`BarcodeScanning.getClient()`). Si no hay cámara (o la etiqueta está rota), ofrece botón de **Entrada Manual** (`EntradaManualCodigoScreen`).
2. **Motor Háptico de Vibración (`HapticFeedbackHelper.kt`):**
   * Usa `android.permission.VIBRATE`, compatible con `VibratorManager` (Android 12+) y `Vibrator` clásico (Android 7–11).
   * `vibrarExito()` (pulso corto de 80 ms) al detectar código; `vibrarAlerta()` (doble pulso) si el código no existe o el producto está en quiebre de stock.

### 5.5 Microservicios Backend Propios (`backend-microservicios/`)

| Microservicio | Puerto | Endpoints Principales | Detalle Técnico Clave |
| :--- | :---: | :--- | :--- |
| **`ms-usuarios`** | `8081` | `POST /api/usuarios/login`, `/registro`, `PUT /recuperar`, CRUD `/api/usuarios`, CRUD `/api/tiendas` | Semilla automática de los 4 usuarios BexAI y las 4 tiendas + `GlobalExceptionHandler`. |
| **`ms-productos`** | `8082` | `GET /api/productos`, `/codigo/{ean}`, `POST`, `PUT /{id}`, `PATCH /{id}/stock`, `DELETE /{id}` | Valida códigos duplicados, sincroniza automáticamente al abrir el catálogo y usa `GlobalExceptionHandler` para devolver JSON limpio (`400`/`404`/`409`). |
| **`ms-movimientos`** | `8083` | `GET /api/movimientos`, `/codigo/{ean}`, `POST /api/movimientos`, `GET /api/alertas/quiebres`, `/resumen` | Registra auditoría histórica de entradas, salidas, conteos y reposiciones. |

### 5.6 Consumo de API Externa (`mindicador.cl`)
* **Archivo:** `data/remote/ExternalCurrencyApiService.kt`
* Consulta `GET https://mindicador.cl/api/dolar` (Dólar Observado del Banco Central de Chile).
* `DashboardGerencialScreen` muestra el dólar del día y convierte la **valorización total del inventario** (`sumOf { precio * stock }`) de **CLP a USD** en tiempo real, con botón de refresco manual.
* `DetalleProductoScreen` también muestra el precio unitario de cada producto en **CLP y USD**.

### 5.7 Tema Visual BexAI, Ícono Propio y Exportación CSV Real
* **Tema Corporativo (`ui/theme/Color.kt` y `Theme.kt`):** Paleta fija BexAI (Azul Marino `#07224D`, Azul Primario `#0D47A1`, Teal `#00897B`, Ámbar `#D97706`) con `dynamicColor = false` para que la marca se vea igual en cualquier marca de teléfono.
* **Ícono Corporativo (`res/drawable/ic_launcher_background.xml` y `ic_launcher_foreground.xml`):** Ícono adaptativo vectorial con degradado BexAI y cubo isométrico de inventario dentro de un visor de escáner.
* **Exportación CSV Real (`ExportarReportesScreen.kt`):** Lee los registros reales desde Room (`Consolidado Global`, `Quiebres de Stock` o `Auditoría de Movimientos`), genera un archivo `.csv` con BOM UTF-8 (delimitador `;` para Excel o `,` estándar), lo guarda en almacenamiento local, muestra una **vista previa** en pantalla y permite enviarlo por WhatsApp/Gmail/Drive usando `Intent.ACTION_SEND`.

### 5.8 Las 12 Pruebas Automatizadas (`app/src/test/...`)
Todas siguen el patrón **AAA** (*Arrange – Act – Assert*) y corren con `.\gradlew.bat :app:testDebugUnitTest`. Cada suite tiene **3 tests** y cada test agrupa varios escenarios con todas sus aserciones:

| Suite | Tests | Qué comprueba |
| :--- | :---: | :--- |
| `LogicaJunitTest` | 3 | Polimorfismo de `PerfilAcceso`, métricas del dashboard, conversión CLP→USD, validación de reposición y `ProductoFormModel`, sin Android ni mocks (9 escenarios). |
| `AutenticacionMockkTest` | 3 | Login y registro: correo/clave inválidos, usuario no registrado, clave incorrecta, éxito, perfiles rápidos y limpieza de estado (12 escenarios). |
| `InventarioCoberturaTest` | 3 | Catálogo, ajustes, reposición, historial, edición de perfil, tiendas, API externa y repositorios Offline-First con MockK (40 escenarios). |
| `ProductoFormularioComposeTest` | 3 | Render de `ProductoFormulario`, errores, callbacks, bloqueo al guardar, botón escanear, guardar y volver con Robolectric (7 escenarios). |

**Cobertura JaCoCo:** `88,73%` de instrucciones y `94,48%` de líneas sobre
ViewModel/Repository/`PerfilAcceso`/`ProductoFormModel`/`CurrencyExchangeProvider`.
El umbral del 80% se valida con `.\gradlew.bat :app:jacocoTestCoverageVerification`.

### 5.9 Firma Digital y APK Release
* **Keystore:** `app/keystore/multitienda-release.jks` (formato `PKCS12`, algoritmo `RSA 2048-bit`, alias `multitienda-release`, clave `bexai2026`).
* **Configuración:** bloque `signingConfigs.release` en `app/build.gradle.kts`.
* **Build local:** `.\gradlew.bat :app:assembleRelease` genera el APK optimizado con R8 y firmado con **APK Signature Scheme v2**, guardado en `apk/multitienda-release-signed.apk`.
* **Build cloud:** `release` usa las URLs de Render en `BuildConfig`; `debug` usa el backend local. Si cambian las URLs, recompila con `-PMULTITIENDA_USUARIOS_URL=...` (ver [`RENDER_DESPLIEGUE.md`](RENDER_DESPLIEGUE.md)).

---

## 6. Recorrido Paso a Paso de 3 Flujos Reales

### Flujo A: ¿Qué pasa cuando inicias sesión?
1. `LoginScreen` llama a `viewModel.login()` al presionar **Ingresar**.
2. `LoginViewModel` valida formato de correo y que la contraseña no esté vacía.
3. Llama a `UsuarioRepository.autenticar(email, password)`:
   * Primero intenta `POST http://.../api/usuarios/login` en **`ms-usuarios:8081`**.
   * Si el servidor responde, sincroniza el usuario en Room y devuelve `Exito`.
   * Si el servidor está apagado, autentica directamente contra la tabla `usuarios` de **Room**.
4. `AppNavigation` recibe `nombre` y `puesto`, guarda el estado de sesión y navega a `MenuPrincipalScreen`.
5. `MenuPrincipalScreen` ejecuta `PerfilAcceso.desdeRol(rol)` y dibuja **solo las tarjetas permitidas** para esa subclase.

### Flujo B: ¿Qué pasa cuando un Operador escanea y descuenta stock?
1. `ScannerScreen` abre **CameraX** y **ML Kit** lee el código EAN-13 (ej. `7801234567890`).
2. `HapticFeedbackHelper.vibrarExito()` hace vibrar el teléfono y navega a `ResultadoScannerScreen`.
3. `ResultadoScannerScreen` busca el código en `ProductoRepository` y muestra su ficha (si `stock <= stockMinimo`, vibra en modo alerta).
4. El operador toca **Ajustar Stock** → `FormularioAjusteScreen` elige `"Salida"` y cantidad → `AjusteViewModel.registrar()` verifica que `cantidad <= producto.stock`.
5. `ProductoRepository.actualizarStock()` actualiza Room y envía `PATCH /api/productos/{id}/stock` a **`ms-productos:8082`**.
6. `MovimientoRepository.registrar()` guarda la transacción en Room y envía `POST /api/movimientos` a **`ms-movimientos:8083`**.
7. Como Room emite por `Flow`, el **Catálogo**, el **Historial**, las **Alertas** y el **Dashboard** se actualizan automáticamente al instante.

### Flujo C: ¿Qué pasa cuando Gerencia abre el Dashboard y exporta un CSV?
1. Al abrir `DashboardGerencialScreen`, `DashboardViewModel` hace dos cosas en paralelo:
   * Escucha `productoRepository.productos` (Room + sync desde `ms-productos`) y calcula en vivo `MetricasDashboard` (`totalSkus`, `totalUnidades`, `totalQuiebres`, `porcentajeQuiebre`, `valorizacionTotalClp`).
   * Llama a `CurrencyExchangeProvider.cargarDolar()`, que consulta `GET https://mindicador.cl/api/dolar` y convierte `valorizacionTotalClp` a dólares (`US$`).
2. Al entrar a `ExportarReportesScreen` y presionar **Generar Archivo CSV**, se leen los registros reales actuales desde Room en `Dispatchers.IO`, se arma el texto CSV escapado con BOM UTF-8, se escribe el archivo `.csv` en el dispositivo, se muestra la vista previa y se habilita el botón **Compartir** (`Intent.ACTION_SEND`).

---

## 7. Respuestas Rápidas para la Defensa (en 10 segundos)

1. **¿Qué arquitectura usa la app?**  
   *MVVM + Repository Pattern (Offline-First) + Single-Activity en Jetpack Compose, conectada a 3 microservicios Spring Boot y una API externa mediante Retrofit.*
2. **¿Por qué usan `StateFlow` y `Flow`?**  
   *Para programación reactiva: cuando cambia un dato en Room o el ViewModel actualiza su estado, la UI de Compose se recompone sola sin recargar pantallas manualmente.*
3. **¿Por qué `_state` es privado y `state` es público?**  
   *Encapsulamiento (Backing Property): solo el ViewModel puede modificar `_state`; las pantallas solo pueden leer `state`.*
4. **¿Qué pasa si los microservicios están apagados o se cae Internet?**  
   *Gracias al patrón Offline-First, todas las operaciones siguen funcionando sobre Room SQLite local, y el Dólar Observado usa un valor referencial automático (`$950 CLP`). La app nunca se cae.*
5. **¿Dónde aplican herencia y polimorfismo?**  
   *En `modelo/PerfilAcceso.kt`: clase abstracta con 4 subclases (`PerfilOperador`, `PerfilBodega`, `PerfilAuditor`, `PerfilGerencial`) que sobrescriben sus permisos con `override fun`.*
6. **¿Por qué eligieron "Auditor de Calidad" como 4° rol en vez de un Admin genérico?**  
   *Por separación de funciones en control de inventario: el Auditor fiscaliza diferencias e historial sin poder manipular el catálogo maestro (a diferencia del Encargado de Bodega), y el Gerencial supervisa la red global y decide la apertura/cierre de sucursales sin tocar stock.*
7. **¿Cómo funciona la conexión si ejecutan la app en un celular físico?**  
   *En local, el script `iniciar-microservicios.bat` ejecuta `adb reverse` para los puertos `8081`, `8082` y `8083`, y `RetrofitClient.kt` detecta automáticamente que no es emulador y apunta a `127.0.0.1`. En la demo con backend en la nube, el APK `release` usa las URLs HTTPS de Render compiladas en `BuildConfig`.*
8. **¿Qué recursos nativos ocupa la app?**  
   *Cámara trasera con flash/linterna (CameraX + ML Kit) en `ScannerScreen.kt` y motor háptico de vibración en `HapticFeedbackHelper.kt`.*
9. **¿Cómo prueban la lógica sin depender de Android ni del servidor?**  
   *Con 12 pruebas automatizadas (3 por suite, cada una agrupando escenarios): JUnit puro para reglas, MockK para simular repositorios, `runTest`/`MainDispatcherRule` para corrutinas, JaCoCo para medir cobertura y Robolectric para probar Compose en la JVM.*
10. **¿Cómo verificaron que el APK está realmente firmado?**  
    *Generamos `app/keystore/multitienda-release.jks`, configuramos `signingConfigs.release` en `app/build.gradle.kts`, compilamos con `assembleRelease` y validamos la firma v2 con `apksigner verify --print-certs`.*
11. **¿Cómo se despliega el backend en la nube?**  
    *Cada microservicio tiene un `Dockerfile` multi-stage y un perfil `render` con H2 en memoria. Render inyecta `PORT`, y el APK release consume las URLs HTTPS. El proceso completo está en [`RENDER_DESPLIEGUE.md`](RENDER_DESPLIEGUE.md).*

---

## 8. Comandos Útiles para Repasar o Demostrar en Vivo

```powershell
# 1. Levantar los 3 microservicios + configurar adb reverse USB automáticamente
.\backend-microservicios\iniciar-microservicios.bat

# 2. Correr las 12 pruebas unitarias de la app Android
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:jacocoTestCoverageVerification

# 3. Compilar el APK Release firmado con el keystore .jks
.\gradlew.bat :app:assembleRelease
```
