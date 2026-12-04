# Plan Maestro EFT (`DSY1105`): Checklist de Rúbrica y Trabajo por Fases para 3 Integrantes

> **Asignatura:** Desarrollo de Aplicaciones Móviles (`DSY1105`) — Duoc UC  
> **Evaluación:** Evaluación Final Transversal (EFT — 100% de la pauta final)  
> **Metodología de Equipo:** Avance conjunto **Fase a Fase**. En cada fase participan simultáneamente **Patricio Céspedes**, **Daniel Aedo** y **Angelo Ponce**, asegurando commits distribuidos en todas las capas y dominio completo para la defensa individual de 15 minutos.

---

## 1. Checklist de la Rúbrica: Qué Tenemos vs. Qué Falta

| Indicador | Peso | Qué exige la pauta oficial | Estado Actual | En qué Fase se completa |
| :--- | :---: | :--- | :---: | :---: |
| **IE 1.3.1**<br>*(POO, Herencia y Polimorfismo)* | **10%** | Clases, herencia, **polimorfismo explícito** y manejo de excepciones (`try-catch`). | **🟢 100%** | **Completado (Fase 1)** |
| **IE 2.3.1**<br>*(Modularidad, MVVM y Room)* | **10%** | Estructura modular por paquetes, MVVM y persistencia local Room (`productos`, `movimientos`, `usuarios`). | **🟢 100%** | **Completado (Fase 1)** |
| **IE 2.3.2**<br>*(GitHub y Trello Colaborativo)* | **10%** | Commits distribuidos entre los integrantes, issues cerrados y tablero Trello. | **🟡 80%** | **Fases 1 a 5** |
| **IE 2.4.1**<br>*(2 Recursos Nativos)* | **15%** | Acceso seguro y funcional a al menos 2 recursos nativos integrados en la UI. | **🟢 100%** | **Completado** *(Cámara/Flash + Vibrador)* |
| **IE 3.1.1**<br>*(Pantallas, 4 Roles y Cuenta)* | **15%** | Todas las pantallas funcionales + **4 roles**, **registro**, **recuperar clave**, **editar perfil** y **tema visual propio**. | **🟢 100%** | **Completado (Fase 1 y 2)** |
| **IE 3.1.2**<br>*(Microservicios Propios + CRUD)* | **20%** | Microservicios propios con BD activa, endpoints CRUD y conexión desde la app móvil con **Retrofit**. | **🟡 70%**<br>*(3 microservicios listos + MS-1 conectado con Retrofit; faltan MS-2 y MS-3)* | **Fase 3 (Listo) y Fase 4** |
| **IE 3.1.3**<br>*(API Externa Pública con Retrofit)* | **5%** | Consumir al menos 1 API externa pública vía Retrofit y mostrarla en la UI sin interferir con los microservicios. | **🔴 0%** | **Fase 4** |
| **IE 3.2.1**<br>*(Pruebas Unitarias ≥ 80%)* | **10%** | Pruebas unitarias en `ViewModel` o `Repository` con **JUnit, MockK o Kotest** cubriendo ≥ 80% de la lógica. | **🟡 45%**<br>*(28 tests de Patricio aprobados; faltan suites de Daniel y Angelo)* | **Fase 5** |
| **IE 3.3.1**<br>*(APK Firmado + `.jks` + `README`)* | **5%** | Generar keystore `.jks`, configurar firma en `build.gradle.kts`, dejar APK firmado en el repo y documentar en `README.md`. | **🟢 100%**<br>*(APK firmado v2 verificado + `.jks` + `signingConfigs` listos)* | **Completado (Fase 5 - Patricio)** |

---

## 2. Plan de Trabajo Conjunto Fase a Fase (3 Integrantes en cada Fase)

```mermaid
flowchart LR
    F1["FASE 1 ✅\nPOO Polimorfismo + 4 Roles\n+ Tabla Usuarios + Tema Visual"] --> F2["FASE 2 ✅\nRegistro + Recuperar Clave\n+ Modificar Perfil"]
    F2 --> F3["FASE 3 ✅\n3 Microservicios Spring Boot\n(ms-usuarios, ms-productos, ms-movimientos)"]
    F3 --> F4["FASE 4 🔄\nIntegración Retrofit CRUD\n+ API Externa mindicador.cl"]
    F4 --> F5["FASE 5 ⏳\nTests Unitarios (>80%)\n+ APK Firmado (.jks) + README"]
```

---

### FASE 1 ✅: Base Limpia, POO (Herencia y Polimorfismo), 4° Rol, Persistencia de Usuarios y Tema Visual
**Estado:** Completada por los 3 integrantes.

| Integrante | Entregable Completado |
| :--- | :--- |
| **Patricio** | `modelo/PerfilAcceso.kt` (herencia y polimorfismo de 4 roles) + 4° Rol *Auditor de Calidad* en `LoginScreen` y `MenuPrincipalScreen`. |
| **Daniel** | `modelo/Usuario.kt`, `data/local/UsuarioDAO.kt`, `data/repository/UsuarioRepository.kt` y `AppDatabase.kt` (`version = 3`). |
| **Angelo** | Paleta corporativa en `Color.kt` y `Theme.kt` (`dynamicColor = false`) + `SplashScreen.kt` personalizado. |

---

### FASE 2 ✅: Flujo Obligatorio de Cuenta (Registro, Recuperación de Contraseña y Modificación de Perfil)
**Estado:** Completada por los 3 integrantes.

| Integrante | Entregable Completado |
| :--- | :--- |
| **Patricio** | `RegistroUsuarioScreen.kt`, lógica de registro en `LoginViewModel.kt` y ruta `AppRoutes.REGISTRO`. |
| **Daniel** | `RecuperarPasswordScreen.kt`, `RecuperarPasswordViewModel.kt` y actualización de contraseña en Room. |
| **Angelo** | `EditarPerfilScreen.kt`, `EditarPerfilViewModel.kt` y actualización en tiempo real del perfil en `PerfilUsuarioScreen.kt`. |

---

### FASE 3 ✅: Desarrollo de los Microservicios Backend Propios (`backend-microservicios/`)
**Estado:** Completada y estandarizada por los 3 integrantes.

* **Convención estándar del repositorio:** `backend-microservicios/ms-<modulo>/` + lanzador unificado en 1 clic **`iniciar-microservicios.bat`** / **`iniciar-microservicios.ps1`** (que además ejecuta `adb reverse` automático si hay un celular conectado por USB).
* **Arquitectura acordada:** 3 microservicios Spring Boot autónomos con base de datos H2 persistente en disco (sin Eureka/API Gateway para evitar consumo excesivo de RAM en los PCs del laboratorio Duoc UC).

| Integrante | Carpeta y Puerto | Endpoints CRUD Expuestos |
| :--- | :--- | :--- |
| **Patricio** | **`ms-usuarios`**<br>*(Puerto `8081` — Gradle)* | • `GET /api/usuarios`, `GET /api/usuarios/{id}`, `GET /api/usuarios/email/{email}`<br>• `POST /api/usuarios/login`, `POST /api/usuarios/registro`<br>• `PUT /api/usuarios/recuperar`, `PUT /api/usuarios/{id}`, `DELETE /api/usuarios/{id}`<br>• `GET /api/tiendas`, `GET /api/tiendas/{id}`, `POST /api/tiendas`, `PUT /api/tiendas/{id}`, `DELETE /api/tiendas/{id}` |
| **Daniel** | **`ms-productos`**<br>*(Puerto `8082` — Maven)* | • `GET /api/productos`, `GET /api/productos/{id}`, `GET /api/productos/codigo/{ean}`<br>• `POST /api/productos`, `PUT /api/productos/{id}`<br>• `PATCH /api/productos/{id}/stock`, `DELETE /api/productos/{id}` |
| **Angelo** | **`ms-movimientos`**<br>*(Puerto `8083` — Gradle)* | • `GET /api/movimientos`, `GET /api/movimientos/codigo/{ean}`<br>• `POST /api/movimientos`, `DELETE /api/movimientos/{id}`<br>• `GET /api/alertas/quiebres`, `GET /api/alertas/resumen` |

---

### FASE 4 🔄: Integración de Retrofit en la App Móvil (Microservicios + API Externa Pública)
**Objetivo de la Fase 4:** Completar **`IE 3.1.2` (20%)** + **`IE 3.1.3` (5%)** conectando la app Android con Retrofit tanto a los 3 microservicios propios como a una API externa pública.

* **Detección automática Emulador vs. Celular Físico (en `RetrofitClient.kt`):**
  * Si corre en **Emulador** ➔ apunta automáticamente a `http://10.0.2.2:8081` (`8082` / `8083`).
  * Si corre en **Celular Físico (cable USB + `adb reverse`)** ➔ apunta automáticamente a `http://127.0.0.1:8081` (`8082` / `8083`).
  * Requiere `android:usesCleartextTraffic="true"` y `<uses-permission android:name="android.permission.INTERNET" />` en `AndroidManifest.xml`.
* **Arquitectura *Offline-First*:** Cada repositorio llama primero a Retrofit dentro de un `try-catch` y sincroniza con Room; si el backend no está activo en ese momento, opera contra Room sin cerrarse jamás.

| Integrante | Tareas en la Fase 4 | Archivos que Crea o Modifica (Su Commit) |
| :--- | :--- | :--- |
| **Patricio ✅** | **COMPLETADO:** `RetrofitClient.kt` (auto Emulador/USB + clientes `8081`/`8082`/`8083`/`mindicador.cl`), `UsuarioApiService.kt`, permisos `INTERNET` + `usesCleartextTraffic="true"` y sincronización *Offline-First* en `UsuarioRepository` y `TiendaRepository`. | • `gradle/libs.versions.toml` y `app/build.gradle.kts`<br>• `app/src/main/AndroidManifest.xml`<br>• `data/remote/RetrofitClient.kt` *(Listo)*<br>• `data/remote/UsuarioApiService.kt` *(Listo)*<br>• `data/repository/UsuarioRepository.kt` y `TiendaRepository.kt` |
| **Daniel** | **1. Integración Retrofit CRUD de Productos (`IE 3.1.2`):**<br>Crear `ProductoApiService.kt` con las interfaces `@GET`, `@POST`, `@PUT`, `@PATCH`, `@DELETE` apuntando al puerto `8082` (`ms-productos`).<br>**2. Sincronización *Offline-First*:**<br>Conectar `ProductoRepository.kt` con `ProductoApiService` manteniendo Room como caché local reactiva. | • `data/remote/ProductoApiService.kt` *(Nuevo)*<br>• `data/repository/ProductoRepository.kt` |
| **Angelo** | **1. Integración Retrofit de Movimientos/Alertas (`8083`) y API Externa Pública (`IE 3.1.3` — 5%):**<br>Crear `MovimientoApiService.kt` (puerto `8083`) y `ExternalCurrencyApiService.kt` consumiendo **`https://mindicador.cl/api/dolar`** vía Retrofit.<br>**2. Integración Visual:**<br>Mostrar en `DashboardGerencialScreen.kt` y `DetalleProductoScreen.kt` el valor del Dólar Observado en vivo y la valorización del inventario en **CLP y USD**. | • `data/remote/MovimientoApiService.kt` *(Nuevo)*<br>• `data/remote/ExternalCurrencyApiService.kt` *(Nuevo)*<br>• `data/repository/MovimientoRepository.kt`<br>• `viewmodel/DashboardViewModel.kt`<br>• `ui/screens/gerencial/DashboardGerencialScreen.kt` y `DetalleProductoScreen.kt` |

---

### FASE 5 ⏳: Pruebas Unitarias (≥ 80% Lógica), Firma Digital APK (`.jks`) y Entrega Final
**Objetivo de la Fase 5:** Cumplir el 100% de **`IE 3.2.1` (10%)**, **`IE 3.3.1` (5%)** y **`IE 2.3.2` (10%)**.

| Integrante | Tareas en la Fase 5 | Archivos que Crea o Modifica (Su Commit) |
| :--- | :--- | :--- |
| **Patricio ✅** | **COMPLETADO:** `MockK` + `kotlinx-coroutines-test` configurados; 28 tests aprobados (`PerfilAccesoTest`, `LoginViewModelTest`, `UsuarioRepositoryTest`, `TiendaRepositoryTest`); keystore `app/keystore/multitienda-release.jks`, `signingConfigs` en `app/build.gradle.kts` y APK firmado `apk/multitienda-release-signed.apk` verificado con `apksigner`. | • `app/src/test/.../PerfilAccesoTest.kt` *(Listo)*<br>• `app/src/test/.../LoginViewModelTest.kt` *(Listo)*<br>• `app/src/test/.../UsuarioRepositoryTest.kt` *(Listo)*<br>• `app/src/test/.../TiendaRepositoryTest.kt` *(Listo)*<br>• `app/keystore/multitienda-release.jks` *(Listo)*<br>• `apk/multitienda-release-signed.apk` *(Listo)*<br>• `app/build.gradle.kts` *(Listo)* |
| **Daniel** | **1. Pruebas Unitarias de Catálogo, Ajuste, Recuperación e Historial (`IE 3.2.1`):**<br>Crear `ProductoViewModelTest.kt`, `AjusteViewModelTest.kt`, `RecuperarPasswordViewModelTest.kt` e `HistorialViewModelTest.kt` con **JUnit 4 + MockK**. | • `app/src/test/.../ProductoViewModelTest.kt`<br>• `app/src/test/.../AjusteViewModelTest.kt`<br>• `app/src/test/.../RecuperarPasswordViewModelTest.kt`<br>• `app/src/test/.../HistorialViewModelTest.kt` |
| **Angelo** | **1. Pruebas Unitarias de Dashboard, Reposición y Editar Perfil (`IE 3.2.1`):**<br>Crear `DashboardViewModelTest.kt`, `ReposicionViewModelTest.kt` y `EditarPerfilViewModelTest.kt`.<br>**2. Documentación Final `README.md` y Trello (`IE 2.3.2` y Pág. 5):**<br>Completar `README.md` con todos los puntos exigidos en la página 5 (endpoints propios/externos, ruta `.jks`/APK y evidencia de commits por integrante). | • `app/src/test/.../DashboardViewModelTest.kt`<br>• `app/src/test/.../ReposicionViewModelTest.kt`<br>• `app/src/test/.../EditarPerfilViewModelTest.kt`<br>• `README.md`<br>• `docs/GUIA_ESTUDIO_EQUIPO.md` |
