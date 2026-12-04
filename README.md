# MultiTienda — App Mobile de Inventario Multi-Tienda con Microservicios

> **Institución:** Duoc UC — Escuela de Informática y Telecomunicaciones | CITT  
> **Asignatura:** `DSY1105` — Desarrollo de Aplicaciones Móviles (Evaluación Final Transversal)  
> **Caso:** BexAI — Inventario Descentralizado Multi-Tienda y Bodegas  
> **Arquitectura:** MVVM (*Model - View - ViewModel*) + *Repository Pattern (Offline-First)* + *Single-Activity* + POO Polimórfico + 3 Microservicios Spring Boot  
> **Tecnologías:** Kotlin `2.2.10`, Jetpack Compose (Material 3), Room 3 (SQLite), Retrofit `2.11.0`, OkHttp, CameraX, Google ML Kit Barcode Scanning, Android Vibrator / VibratorManager API, Spring Boot (Java `17` + JPA + H2).

---

## Integrantes del Equipo

| Integrante | Responsabilidad Principal en el Proyecto |
| :--- | :--- |
| **Patricio Céspedes** | Autenticación, Registro de Usuarios, Jerarquía POO Polimórfica de 4 Roles (`PerfilAcceso`), Microservicio `ms-usuarios` (`8081`), Cliente Retrofit Base (`RetrofitClient` + `UsuarioApiService`), Navegación Principal y Firma APK |
| **Daniel Aedo** | Persistencia Local Room v3 (`productos`, `movimientos`, `usuarios`), Recuperación de Contraseña, Catálogo CRUD, Conteo Físico, Control de Diferencias, Microservicio `ms-productos` (`8082`) y Retrofit de Productos |
| **Angelo Ponce** | Recursos Nativos (Cámara CameraX + ML Kit y Respuesta Háptica), Paleta Corporativa BexAI, Edición de Perfil, Dashboard Gerencial, Alertas de Quiebre, Microservicio `ms-movimientos` (`8083`) y Consumo de API Externa (`mindicador.cl`) |

---

## Credenciales y los 4 Perfiles de Acceso Diferenciados

La aplicación cuenta con **4 roles de usuario con privilegios diferenciados** gestionados mediante herencia y polimorfismo en [`PerfilAcceso.kt`](app/src/main/java/com/example/multitienda/modelo/PerfilAcceso.kt), más flujo completo de **Inicio de Sesión**, **Registro de Usuarios**, **Recuperación de Contraseña** y **Edición de Perfil**:

| Rol / Perfil | Correo Corporativo | Contraseña | Nivel y Privilegios Habilitados en la Aplicación |
| :--- | :--- | :---: | :--- |
| **1. Operador de Terreno** | `test1@bexai.cl` / `operador@bexai.cl` | `1234` | • Seleccionar tienda o bodega activa<br>• **Escanear Producto** con cámara (CameraX + ML Kit)<br>• **Registrar Movimiento** directo (Entrada, Salida, Ajuste / Conteo)<br>• **Conteo Físico** y rectificación en pasillo |
| **2. Encargado de Bodega** | `test2@bexai.cl` / `bodega@bexai.cl` | `1234` | • Seleccionar tienda o bodega activa<br>• **Agregar, Editar y Eliminar Productos** del catálogo maestro<br>• **Consultar Stock Disponible** (Catálogo completo)<br>• **Control de Diferencias** (Sistema vs Físico)<br>• **Alertas de Reposición** y solicitud de abastecimiento |
| **3. Auditor de Calidad** | `test4@bexai.cl` / `auditor@bexai.cl` | `1234` | • Seleccionar sucursal auditada<br>• **Auditoría de Diferencias de Stock** (Fiscalización teórico vs físico)<br>• **Historial de Modificaciones** (Trazabilidad completa de transacciones)<br>• **Verificar Catálogo y Existencias** (Inspección y conteo verificador)<br>• **Exportar Informe de Auditoría** (Excel `.xlsx` / `.csv`) |
| **4. Perfil Gerencial** | `test3@bexai.cl` / `gerente@bexai.cl` | `1234` | • **Tablero Analítico (Dashboard)** con KPIs en tiempo real<br>• **Auditoría de Existencias Globales**<br>• **Alertas de Quiebre de Stock**<br>• **Historial de Modificaciones** (Trazabilidad de toda la red)<br>• **Administración de Tiendas** habilitadas/suspendidas<br>• **Exportar Reportes** ejecutivos (Excel `.xlsx` / `.csv`) |

---

## Microservicios Backend y Endpoints (`backend-microservicios/`)

El proyecto incluye **3 microservicios Spring Boot autónomos** con base de datos relacional **H2 persistente en disco** y pruebas de integración con `MockMvc`:

| Microservicio | Puerto | Responsable | Endpoints REST Expuestos | Consola H2 |
| :--- | :---: | :--- | :--- | :--- |
| **[`ms-usuarios`](backend-microservicios/ms-usuarios/README.md)** | `8081` | Patricio Céspedes | `GET/POST/PUT/DELETE /api/usuarios` (`/login`, `/registro`, `/recuperar`, `/email/{email}`, `/{id}`)<br>`GET/POST/PUT/DELETE /api/tiendas` | `http://localhost:8081/h2-console` |
| **[`ms-productos`](backend-microservicios/ms-productos/README.md)** | `8082` | Daniel Aedo | `GET /api/productos`, `GET /api/productos/{id}`, `GET /api/productos/codigo/{ean}`<br>`POST /api/productos`, `PUT /api/productos/{id}`, `PATCH /api/productos/{id}/stock`, `DELETE /api/productos/{id}` | `http://localhost:8082/h2-console` |
| **[`ms-movimientos`](backend-microservicios/ms-movimientos/README.md)** | `8083` | Angelo Ponce | `GET /api/movimientos`, `GET /api/movimientos/codigo/{ean}`, `POST /api/movimientos`, `DELETE /api/movimientos/{id}`<br>`GET /api/alertas/quiebres`, `GET /api/alertas/resumen` | `http://localhost:8083/h2-console` |

> **Arranque en 1 clic:** Haz doble clic en [`backend-microservicios/iniciar-microservicios.bat`](backend-microservicios/iniciar-microservicios.bat) (o ejecuta `.\backend-microservicios\iniciar-microservicios.ps1`). El script levanta los 3 microservicios en ventanas separadas y, si tienes un celular físico conectado por cable USB, ejecuta automáticamente `adb reverse` para los puertos `8081`, `8082` y `8083`.

---

## Funcionalidades e Indicadores de Logro Implementados

1. **Programación Orientada a Objetos: Herencia, Polimorfismo y Excepciones (`IE 1.3.1`):**
   - Clase base abstracta `PerfilAcceso` con 4 subclases polimórficas (`PerfilOperador`, `PerfilBodega`, `PerfilAuditor`, `PerfilGerencial`) que sobrescriben métodos (`override fun`) para resolver dinámicamente permisos y menús, con manejo seguro de excepciones (`try-catch`).
2. **Interfaz Completa, 4 Roles, Flujo de Cuenta y Tema Propio (`IE 3.1.1`):**
   - Arquitectura *Single-Activity* (`MainActivity`) con **26 pantallas** funcionales: Login, Registro de Usuarios, Recuperación de Contraseña, Edición de Perfil, Menú Adaptativo por Rol, Escáner, Catálogo CRUD, Conteo, Diferencias, Historial, Dashboard, Alertas, Tiendas y Reportes.
   - Paleta corporativa propia **BexAI** en `Color.kt` y `Theme.kt` (`dynamicColor = false`).
3. **Persistencia Local con Room v3 y Patrón Repository (`IE 2.3.1`):**
   - Base de datos SQLite local (`AppDatabase`, nombre `"base_productos"`, versión `3`) con 3 tablas (`productos`, `movimientos`, `usuarios`), consultas reactivas mediante `Flow`, semilla automática (`sembrarSiVacio()`) y persistencia de sucursales en `TiendaRepository`.
4. **Acceso a Dos Recursos Nativos del Dispositivo (`IE 2.4.1`):**
   - **Recurso Nativo 1 — Cámara y Flash (`CAMERA`):** Escaneo en tiempo real con **CameraX** y **Google ML Kit** en `ScannerScreen`, con solicitud segura de permisos y respaldo de entrada manual.
   - **Recurso Nativo 2 — Motor Háptico / Vibración (`VIBRATE`):** Confirmación táctil mediante `HapticFeedbackHelper` compatible con `VibratorManager` (Android 12+) y `Vibrator`.
5. **Integración Backend con Retrofit *Offline-First* (`IE 3.1.2`):**
   - [`RetrofitClient.kt`](app/src/main/java/com/example/multitienda/data/remote/RetrofitClient.kt) detecta automáticamente **Emulador** (`10.0.2.2`) vs **Celular Físico USB** (`127.0.0.1` + `adb reverse`) y expone los clientes para los 3 microservicios + `mindicador.cl`.
   - [`UsuarioApiService.kt`](app/src/main/java/com/example/multitienda/data/remote/UsuarioApiService.kt) sincroniza autenticación, registro, recuperación, perfil y tiendas con `ms-usuarios` manteniendo respaldo local en Room/SharedPreferences.
6. **Consumo de API Externa Pública vía Retrofit (`IE 3.1.3`):**
   - [`ExternalCurrencyApiService.kt`](app/src/main/java/com/example/multitienda/data/remote/ExternalCurrencyApiService.kt) consume el endpoint público oficial **`GET https://mindicador.cl/api/dolar`** mediante `RetrofitClient.retrofitApiExterna` y `CurrencyExchangeProvider`.
   - Muestra el **Dólar Observado del día** y la **valorización del stock / precio en CLP y USD en tiempo real** en `DashboardGerencialScreen.kt` y `DetalleProductoScreen.kt`, con respaldo referencial seguro si no hay conexión a Internet.
7. **Pruebas Unitarias y de Integración (`IE 3.2.1`):**
   - **App Android (`app/src/test/`):** [`DashboardViewModelTest.kt`](app/src/test/java/com/example/multitienda/DashboardViewModelTest.kt) (7 tests de KPIs, quiebres, consumo de `mindicador.cl`, fallback sin red y conversión CLP → USD) y [`ReposicionViewModelTest.kt`](app/src/test/java/com/example/multitienda/ReposicionViewModelTest.kt) (7 tests de validación, reposición transaccional, auditoría de movimientos y seed con DAOs en memoria).
   - **Microservicios (`MockMvc`):** Pruebas de integración en `ms-usuarios`, `ms-productos` y `ms-movimientos`.
8. **Firma Digital y Empaquetado de APK (`IE 3.3.1`):**
   - Almacén de llaves (*Keystore*): `app/keystore/multitienda-release.jks` (algoritmo RSA 2048 bits, configurado en `signingConfigs` de `app/build.gradle.kts`).
   - Ejecutable firmado de producción: `apk/multitienda-release-signed.apk` (firmado con esquemas **V1 Jar Signature** y **V2 Full APK Signature**).

---

## API Externa Pública Consumida (`IE 3.1.3`)

| Servicio | URL Base / Endpoint | Método | Uso en la App Android | Respaldo Offline |
| :--- | :--- | :---: | :--- | :--- |
| **Mindicador.cl (Banco Central de Chile)** | `https://mindicador.cl/api/dolar` | `GET` | Dólar Observado del día y conversión en tiempo real de precios y valorización total de stock (**CLP → USD**) en `DashboardGerencialScreen` y `DetalleProductoScreen`. | Valor referencial automático (`$950 CLP`) sin interrumpir la UI. |

---

## Pruebas Unitarias y Verificación (`IE 3.2.1`)

Para ejecutar la batería de pruebas unitarias de la app Android desde la raíz del repositorio:

```powershell
# Windows (usando el JDK integrado de Android Studio)
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest --no-daemon
```

Para ejecutar las pruebas de integración `MockMvc` del microservicio de Movimientos y Alertas:

```powershell
Set-Location backend-microservicios\ms-movimientos
.\gradlew.bat test --no-daemon
```

---

## Firma Digital y Generación del APK (`IE 3.3.1`)

1. **Keystore de firma:** `app/keystore/multitienda-release.jks` *(configurado en el bloque `signingConfigs` de `app/build.gradle.kts` en la rama de firma final)*.
2. **Ruta del APK firmado:** `apk/multitienda-release-signed.apk`.
3. **Generación desde Android Studio:** **Build ➔ Generate Signed Bundle / APK... ➔ APK** ➔ seleccionar `.jks` ➔ variante `release` ➔ marcar firmas **V1** y **V2** ➔ **Create**.
4. **Generación por CLI:** `.\gradlew.bat :app:assembleRelease`.

---

## Colaboración, Ramas y Aportes por Integrante (`IE 2.3.2`)

| Integrante | Ramas Principales (Fases 1 a 5) | Aportes Técnicos Clave |
| :--- | :--- | :--- |
| **Patricio Céspedes** | `feat/fase1-patricio-poo-4roles`, `feat/fase3-patricio-ms-usuarios`, `feat/fase4-patricio-retrofit-usuarios` | POO polimórfico (`PerfilAcceso` + 4° rol Auditor), `RegistroUsuarioScreen`, Microservicio `ms-usuarios` (`8081`), `RetrofitClient` auto Emulador/USB, `UsuarioApiService`, pruebas de Auth y firma APK (`.jks`). |
| **Daniel Aedo** | `feat/fase1-daniel-usuarios-room`, `feat/fase2-daniel-recuperar-password`, `feat/fase3-daniel-microservicio-productos`, `feat/fase4-daniel-retrofit-productos` | Room v3 (`Usuario`, `UsuarioDAO`, `UsuarioRepository`), `RecuperarPasswordScreen`, Microservicio `ms-productos` (`8082`), `ProductoApiService` + sincronización CRUD Offline-First y pruebas de catálogo/ajuste/historial. |
| **Angelo Ponce** | `feat/fase1-angelo-tema-visual`, `feat/fase2-angelo-editar-perfil`, `feat/fase3-angelo-ms-movimientos`, `feat/fase4-angelo-api-externa`, `feat/fase5-angelo-tests-docs` | Paleta corporativa BexAI (`Color.kt`, `Theme.kt`, `dynamicColor=false`), `SplashScreen` EFT, `EditarPerfilScreen` + `EditarPerfilViewModel`, Microservicio `ms-movimientos` (`8083`), consumo de API externa `mindicador.cl` (`ExternalCurrencyApiService`), `DashboardViewModelTest`, `ReposicionViewModelTest` y documentación EFT. |

---

## Documentación Técnica y Planificación (`docs/`)

* [`docs/PLAN_ENTREGA_FINAL_EFT.md`](docs/PLAN_ENTREGA_FINAL_EFT.md) — Checklist de la rúbrica EFT y plan de trabajo conjunto Fase a Fase para los 3 integrantes.
* [`docs/GUIA_ESTUDIO_EQUIPO.md`](docs/GUIA_ESTUDIO_EQUIPO.md) — Guía maestra de estudio (MVVM, Room, Compose, recursos nativos y recetario de modificaciones en vivo).
* [`docs/PREGUNTAS_RONDA_TECNICA.md`](docs/PREGUNTAS_RONDA_TECNICA.md) — Mapa rápido *"¿Dónde está cada cosa en el código?"* con archivo y línea exacta para la defensa oral.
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
└── app/src/main/java/com/example/multitienda/
    ├── MainActivity.kt                    # Actividad única contenedora
    ├── data/
    │   ├── local/                         # Room v3: AppDatabase, ProductoDAO, MovimientoDAO, UsuarioDAO
    │   ├── remote/                        # RetrofitClient (auto Emulador/USB), UsuarioApiService, ExternalCurrencyApiService
    │   └── repository/                    # ProductoRepository, MovimientoRepository, UsuarioRepository, TiendaRepository
    ├── modelo/                            # PerfilAcceso (POO), Producto, Movimiento, Usuario, ProductoFormModel
    ├── viewmodel/                         # Login, RecuperarPassword, EditarPerfil, Producto, Ajuste, Dashboard, Historial, Reposicion
    ├── util/                              # HapticFeedbackHelper
    ├── ui/
    │   ├── components/                    # BotonAccion, CustomTextField, ProductoCard, ProductoFormulario
    │   ├── navigation/                    # AppRoutes, AppNavigation, InventarioNavigation
    │   ├── theme/                         # Color (Paleta BexAI), Theme (dynamicColor=false), Type
    │   └── screens/                       # auth/, home/, operador/, scanner/, inventario/, gerencial/
    └── test/                              # DashboardViewModelTest, ReposicionViewModelTest (JUnit 4)
```

---

## Pasos para Levantar el Proyecto (Android Studio Rabbit 2 y Rabbit 1 en Duoc UC)

### 1. Levantar los Microservicios Backend
1. Conecta tu celular Android por cable USB *(con Depuración USB activada)* o inicia tu emulador en Android Studio.
2. Haz doble clic en **`backend-microservicios/iniciar-microservicios.bat`** para levantar los puertos `8081`, `8082` y `8083` (configura `adb reverse` automáticamente si hay un celular conectado).

### 2. Ejecutar la App Android
* **En Android Studio Rabbit 2 (Por defecto):** Clona el repo, abre el proyecto, ejecuta **Sync Project with Gradle Files** (`Ctrl + Shift + O`) y presiona **Run 'app'** (`Shift + F10`).
* **En PCs de Laboratorio Duoc UC (Android Studio Rabbit 1):**
  1. En `gradle/libs.versions.toml` (línea 2), cambia `agp = "9.5.0"` por la versión que indique el mensaje de Rabbit 1 (ej. `"9.4.0"` o `"9.1.0"`).
  2. Si cambias `gradle-9.6.0-bin.zip` en `gradle/wrapper/gradle-wrapper.properties`, borra la línea 4 (`distributionSha256Sum=...`).
  3. Si `optimization { ... }` en `app/build.gradle.kts` se marca en rojo, reemplázalo por `isMinifyEnabled = false`, y verifica tener **Android API 37** en **Tools ➔ SDK Manager**.

### Solución Rápida si el Emulador se Queda Pegado
En **Device Manager** haz clic en los tres puntos (`⋮`) al lado del emulador ➔ **Stop** ➔ **Cold Boot Now** (o **Wipe Data**) y vuelve a darle **Play (▶)**.
