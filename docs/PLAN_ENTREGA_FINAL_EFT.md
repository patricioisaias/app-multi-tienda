# Plan Maestro EFT (`DSY1105`): Checklist de Rúbrica y Estado Final (100% + Render)

> **Asignatura:** Desarrollo de Aplicaciones Móviles (`DSY1105`) — Duoc UC  
> **Evaluación:** Evaluación Final Transversal (EFT — 100% de la pauta final)  
> **Integrantes:** Patricio Céspedes, Daniel Aedo y Angelo Ponce  
> **Estado General:** ✅ **Fases 1 a 5 COMPLETADAS + backend listo para Render** (12 tests automatizados con escenarios consolidados, 88,73% de instrucciones y 94,48% de líneas cubiertas, 3 microservicios operativos en local y Docker, API externa `mindicador.cl`, APK firmado con modo local/cloud y documentación de despliegue).

---

## 1. Checklist Final de la Rúbrica (100% Cubierto)

| Indicador | Peso | Qué exige la pauta oficial | Estado Final | Evidencia en el Repositorio |
| :--- | :---: | :--- | :---: | :--- |
| **IE 1.3.1**<br>*(POO, Herencia y Polimorfismo)* | **10%** | Clases, herencia, **polimorfismo explícito** y manejo de excepciones (`try-catch`). | **🟢 100%** | `modelo/PerfilAcceso.kt` (4 subclases polimórficas) + `LogicaJunitTest.kt`. |
| **IE 2.3.1**<br>*(Modularidad, MVVM y Room)* | **10%** | Estructura modular por paquetes, MVVM y persistencia local Room (`productos`, `movimientos`, `usuarios`). | **🟢 100%** | `data/local/AppDatabase.kt` (v3, 3 tablas), DAOs y Repositories desacoplados. |
| **IE 2.3.2**<br>*(GitHub y Trello Colaborativo)* | **10%** | Commits distribuidos entre los integrantes, PRs/ramas por fase y tablero Trello. | **🟢 100%** | 65+ commits distribuidos entre Patricio, Daniel y Angelo con ramas y PRs fusionados en `master`. |
| **IE 2.4.1**<br>*(2 Recursos Nativos)* | **15%** | Acceso seguro y funcional a al menos 2 recursos nativos integrados en la UI. | **🟢 100%** | Cámara + Flash (`ScannerScreen.kt` con CameraX + ML Kit) y Vibración (`HapticFeedbackHelper.kt`). |
| **IE 3.1.1**<br>*(Pantallas, 4 Roles y Cuenta)* | **15%** | Todas las pantallas funcionales + **4 roles**, **registro**, **recuperar clave**, **editar perfil** y **tema visual propio**. | **🟢 100%** | 26 pantallas funcionales, 4 roles, `RegistroUsuarioScreen`, `RecuperarPasswordScreen`, `EditarPerfilScreen`, ícono propio BexAI, transiciones suaves, exportación CSV real y paleta BexAI (`dynamicColor = false`). |
| **IE 3.1.2**<br>*(Microservicios Propios + CRUD)* | **20%** | Microservicios propios con BD activa, endpoints CRUD y conexión desde la app móvil con **Retrofit**. | **🟢 100%** | `ms-usuarios` (`8081`), `ms-productos` (`8082` con `GlobalExceptionHandler`) y `ms-movimientos` (`8083`) + `RetrofitClient.kt`, `UsuarioApiService`, `ProductoApiService` (sincronización automática), `MovimientoApiService` en modo *Offline-First*. |
| **IE 3.1.3**<br>*(API Externa Pública con Retrofit)* | **5%** | Consumir al menos 1 API externa pública vía Retrofit y mostrarla en la UI sin interferir con los microservicios. | **🟢 100%** | `ExternalCurrencyApiService.kt` consumiendo `https://mindicador.cl/api/dolar` integrado en `DashboardGerencialScreen` y `DetalleProductoScreen`. |
| **IE 3.2.1**<br>*(Pruebas Unitarias ≥ 80%)* | **10%** | Pruebas unitarias en `ViewModel` o `Repository` con **JUnit, MockK o Kotest** cubriendo ≥ 80% de la lógica. | **🟢 100%** | **12 tests** (3 por suite, cada uno agrupa varios escenarios) en 4 suites: `LogicaJunitTest` (JUnit), `AutenticacionMockkTest` (MockK + coroutines), `InventarioCoberturaTest` (repositorios + JaCoCo) y `ProductoFormularioComposeTest` (Compose + Robolectric). Cobertura: **88,73% instrucciones / 94,48% líneas**. |
| **IE 3.3.1**<br>*(APK Firmado + `.jks` + `README`)* | **5%** | Generar keystore `.jks`, configurar firma en `build.gradle.kts`, dejar APK firmado en el repo y documentar en `README.md`. | **🟢 100%** | `app/keystore/multitienda-release.jks`, `signingConfigs.release` en `app/build.gradle.kts`, `apk/multitienda-release-signed.apk` verificado con `apksigner` y `README.md` completo. |

---

## 2. Resumen de Fases Completadas por los 3 Integrantes

* **Fase 1 ✅:** POO Polimórfico + 4° Rol Auditor (Patricio), Room v3 `Usuario` (Daniel), Paleta BexAI + `SplashScreen` (Angelo).
* **Fase 2 ✅:** `RegistroUsuarioScreen` (Patricio), `RecuperarPasswordScreen` (Daniel), `EditarPerfilScreen` (Angelo).
* **Fase 3 ✅:** `ms-usuarios:8081` + lanzador `iniciar-microservicios.bat` (Patricio), `ms-productos:8082` (Daniel), `ms-movimientos:8083` (Angelo).
* **Fase 4 ✅:** `RetrofitClient` (auto Emulador/USB) + `UsuarioApiService` + `MovimientoApiService` (Patricio), `ProductoApiService` + sincronización CRUD (Daniel), `ExternalCurrencyApiService` `mindicador.cl` + UI CLP/USD (Angelo).
* **Fase 5 ✅:** Suite consolidada de **12 tests automatizados** (3 por suite, agrupando escenarios) en 4 enfoques (JUnit puro, MockK, repositorios con JaCoCo y Compose/Robolectric), ícono corporativo BexAI, transiciones suaves en `NavHost`, exportación CSV real desde Room, `GlobalExceptionHandler` en `ms-productos`, `.jks`, APK firmado final verificado y documentación actualizada.
* **Fase 6 ✅ (Render):** Dockerfiles multi-stage para los 3 microservicios, perfil `render` con H2 en memoria, puerto dinámico `PORT`, blueprint `render.yaml`, `RetrofitClient` con modo debug local / release cloud, timeouts de 30 s/60 s, tráfico HTTP restringido a debug y guía [`RENDER_DESPLIEGUE.md`](RENDER_DESPLIEGUE.md).
