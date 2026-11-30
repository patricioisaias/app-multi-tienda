# Plan Maestro EFT (`DSY1105`): Checklist de Rúbrica y Trabajo por Fases para 3 Integrantes

> **Asignatura:** Desarrollo de Aplicaciones Móviles (`DSY1105`) — Duoc UC  
> **Evaluación:** Evaluación Final Transversal (EFT — 100% de la pauta final)  
> **Metodología de Equipo:** Avance conjunto **Fase a Fase**. En cada fase participan simultáneamente **Patricio Céspedes**, **Daniel Aedo** y **Angelo PonSES / Valenzuela**, asegurando commits distribuidos en todas las capas y dominio completo para la defensa individual de 15 minutos.

---

## 1. Checklist de la Rúbrica: Qué Tenemos vs. Qué Falta

| Indicador | Peso | Qué exige la pauta oficial | Estado Actual |En qué Fase se completa |
| :--- | :---: | :--- | :---: | :---: |
| **IE 1.3.1**<br>*(POO, Herencia y Polimorfismo)* | **10%** | Clases, herencia, **polimorfismo explícito** y manejo de excepciones (`try-catch`). | **🟡 70%** | **Fase 1** |
| **IE 2.3.1**<br>*(Modularidad, MVVM y Room)* | **10%** | Estructura modular por paquetes, MVVM y persistencia local Room funcionando. | **🟢 100%** | **Listo (Fase 1)** |
| **IE 2.3.2**<br>*(GitHub y Trello Colaborativo)* | **10%** | Commits distribuidos entre los integrantes, issues cerrados y tablero Trello. | **🟡 60%** | **Fases 1 a 5** |
| **IE 2.4.1**<br>*(2 Recursos Nativos)* | **15%** | Acceso seguro y funcional a al menos 2 recursos nativos integrados en la UI. | **🟢 100%** | **Listo** *(Cámara/Flash + Vibrador)* |
| **IE 3.1.1**<br>*(Pantallas, 4 Roles y Cuenta)* | **15%** | Todas las pantallas funcionales + **4 roles**, **registro**, **recuperar clave**, **editar perfil** y **tema visual propio**. | **🟡 65%** | **Fase 1 y Fase 2** |
| **IE 3.1.2**<br>*(Microservicios Propios + CRUD)* | **20%** | Microservicios propios con BD activa, endpoints CRUD y conexión desde la app móvil con **Retrofit**. | **🔴 0%** | **Fase 3 y Fase 4** |
| **IE 3.1.3**<br>*(API Externa Pública con Retrofit)* | **5%** | Consumir al menos 1 API externa pública vía Retrofit y mostrarla en la UI sin interferir con los microservicios. | **🔴 0%** | **Fase 4** |
| **IE 3.2.1**<br>*(Pruebas Unitarias ≥ 80%)* | **10%** | Pruebas unitarias en `ViewModel` o `Repository` con **JUnit, MockK o Kotest** cubriendo ≥ 80% de la lógica. | **🔴 5%** | **Fase 5** |
| **IE 3.3.1**<br>*(APK Firmado + `.jks` + `README`)* | **5%** | Generar keystore `.jks`, configurar firma en `build.gradle.kts`, dejar APK firmado en el repo y documentar en `README.md`. | **🔴 20%** | **Fase 5** |

---

## 2. Plan de Trabajo Conjunto Fase a Fase (3 Integrantes en cada Fase)

```mermaid
flowchart LR
    F1["FASE 1\nPOO Polimorfismo + 4 Roles\n+ Tabla Usuarios + Tema Visual"] --> F2["FASE 2\nRegistro + Recuperar Clave\n+ Modificar Perfil"]
    F2 --> F3["FASE 3\n3 Microservicios Backend\n(Usuarios, Productos, Movimientos)"]
    F3 --> F4["FASE 4\nIntegración Retrofit CRUD\n+ API Externa mindicador.cl"]
    F4 --> F5["FASE 5\nTests Unitarios (>80%)\n+ APK Firmado (.jks) + README"]
```

---

### FASE 1: Base Limpia, POO (Herencia y Polimorfismo), 4° Rol, Persistencia de Usuarios y Tema Visual
**Objetivo de la Fase 1:** Cumplir el 100% de **`IE 1.3.1` (10%)** y la primera mitad de los requisitos obligatorios de la página 3 (*4 roles diferenciados, base de usuarios en Room y personalización visual propia*).

* **Paso 0 (Sincronización inicial):** Fusionar la rama `origin/fix/tiendas-y-logica` en `master` para que los 3 partan con el bug de tiendas corregido.

| Integrante | Tareas en la Fase 1 | Archivos que Crea o Modifica (Su Commit) |
| :--- | :--- | :--- |
| **Patricio** | **1. POO con Herencia y Polimorfismo Explícito (`IE 1.3.1`):**<br>Crear clase abstracta `PerfilAcceso` y 4 subclases polimórficas (`PerfilOperador`, `PerfilBodega`, `PerfilAuditor`, `PerfilGerencial`) que sobrescriban métodos con `override fun` (`obtenerPermisos()`, `puedeModificarCatalogo()`, `obtenerRutaInicial()`).<br>**2. Incorporar el 4° Rol obligatorio (`Auditor de Calidad`):**<br>Habilitar el 4° perfil (`test4@bexai.cl` / `auditor@bexai.cl`) con chip de acceso rápido y menú exclusivo de auditoría (*Control de Diferencias*, *Historial*, *Consultar Stock* y *Exportar Reportes*). | • `modelo/PerfilAcceso.kt` *(Nuevo)*<br>• `ui/screens/home/MenuPrincipalScreen.kt` |
| **Daniel** | **1. Persistencia Real de Usuarios en Room (`IE 2.3.1`):**<br>Crear la entidad `@Entity(tableName = "usuarios") Usuario.kt` y `UsuarioDAO.kt` para que los usuarios (incluyendo los que se registren o cambien su clave en la Fase 2) queden guardados en SQLite.<br>**2. Repositorio y Semilla de 4 Usuarios:**<br>Registrar `Usuario::class` en `AppDatabase.kt` (subiendo a `version = 3`) y crear `UsuarioRepository.kt` con la semilla inicial de los 4 roles. | • `modelo/Usuario.kt` *(Nuevo)*<br>• `data/local/UsuarioDAO.kt` *(Nuevo)*<br>• `data/local/AppDatabase.kt`<br>• `data/repository/UsuarioRepository.kt` *(Nuevo)* |
| **Angelo** | **1. Personalización Visual Propia del Equipo (Pág. 3):**<br>Reemplazar los colores por defecto de Android Studio (`Purple40`/`Purple80`) en `Color.kt` y `Theme.kt` por una paleta corporativa propia de **BexAI MultiTienda** y fijar `dynamicColor = false` para que la identidad visual se vea siempre igual en cualquier teléfono.<br>**2. Mejora Visual de Identidad y Splash:**<br>Personalizar `SplashScreen.kt` y cabeceras con los nuevos colores corporativos y versión EFT. | • `ui/theme/Color.kt`<br>• `ui/theme/Theme.kt`<br>• `ui/screens/auth/SplashScreen.kt` |

---

### FASE 2: Flujo Obligatorio de Cuenta (Registro, Recuperación de Contraseña y Modificación de Perfil)
**Objetivo de la Fase 2:** Cumplir el 100% de **`IE 3.1.1` (15%)** y el requisito obligatorio de la página 3: *"Inicio de sesión, registro de usuarios, recuperación de contraseña y modificación de perfil como parte obligatoria de los requerimientos del contexto"*.

| Integrante | Tareas en la Fase 2 | Archivos que Crea o Modifica (Su Commit) |
| :--- | :--- | :--- |
| **Patricio** | **1. Pantalla y Lógica de Registro de Usuarios:**<br>Crear `RegistroUsuarioScreen.kt` con campos validados (Nombre completo, Correo `@bexai.cl`, Contraseña, Confirmar Contraseña y Selector de Rol entre los 4 perfiles).<br>**2. Conexión con Login y Navegación:**<br>Agregar botón *"¿No tienes cuenta? Regístrate aquí"* en `LoginScreen.kt` y conectar el alta en `LoginViewModel.kt` guardando en `UsuarioRepository`. | • `ui/screens/auth/RegistroUsuarioScreen.kt` *(Nuevo)*<br>• `ui/screens/auth/LoginScreen.kt`<br>• `viewmodel/LoginViewModel.kt`<br>• `ui/navigation/AppRoutes.kt` y `AppNavigation.kt` |
| **Daniel** | **1. Pantalla y Lógica de Recuperación de Contraseña:**<br>Crear `RecuperarPasswordScreen.kt` donde el usuario ingresa su correo registrado y define una nueva contraseña validada.<br>**2. Actualización en Room:**<br>Agregar consulta `actualizarPassword(email, nuevaPass)` en `UsuarioDAO.kt` / `UsuarioRepository.kt` y enlazarla desde *"¿Olvidaste tu contraseña?"* en `LoginScreen.kt`. | • `ui/screens/auth/RecuperarPasswordScreen.kt` *(Nuevo)*<br>• `data/local/UsuarioDAO.kt`<br>• `data/repository/UsuarioRepository.kt` |
| **Angelo** | **1. Pantalla y Lógica de Modificación de Perfil:**<br>Crear `EditarPerfilScreen.kt` (o formulario editable en `PerfilUsuarioScreen.kt`) para que el usuario con sesión iniciada pueda modificar su **Nombre**, **Puesto/Rol** o **Contraseña**, con validaciones y feedback háptico al guardar.<br>**2. Reflejo en Tiempo Real:**<br>Actualizar el estado del usuario activo en `AppNavigation.kt` para que el nuevo nombre se vea de inmediato en el Menú Principal. | • `ui/screens/home/EditarPerfilScreen.kt` *(Nuevo)*<br>• `ui/screens/home/PerfilUsuarioScreen.kt` |

---

### FASE 3: Desarrollo de los Microservicios Backend Propios (`backend-microservicios/`)
**Objetivo de la Fase 3:** Cumplir la mitad backend de **`IE 3.1.2` (20%)**: *"Construye y entrega todos los microservicios requeridos. Cada microservicio debe estar correctamente programado, con base de datos activa y endpoints funcionales"*.

* **Estructura en el repositorio:** Carpeta `backend-microservicios/` en la raíz del repositorio (como exige la página 5: *"Código fuente de microservicios y app móvil"*), desarrollada en **Spring Boot (Java/Kotlin)** con base de datos activa.

| Integrante | Microservicio Asignado en la Fase 3 | Endpoints CRUD que Expone (Su Commit) |
| :--- | :--- | :--- |
| **Patricio** | **Microservicio 1: Usuarios, Autenticación y Sucursales**<br>*(Puerto `8081` o módulo `/api/usuarios` y `/api/tiendas`)* | • `POST /api/usuarios/login` (Autenticación)<br>• `POST /api/usuarios/registro` (Crear usuario)<br>• `PUT /api/usuarios/recuperar` (Recuperar contraseña)<br>• `PUT /api/usuarios/{id}` (Modificar perfil)<br>• `GET /api/tiendas` y `PUT /api/tiendas/{id}` (Activar/Desactivar tienda) |
| **Daniel** | **Microservicio 2: Catálogo de Productos e Inventario**<br>*(Puerto `8082` o módulo `/api/productos`)* | • `GET /api/productos` (Listar catálogo completo)<br>• `GET /api/productos/codigo/{ean}` (Buscar por código de barras)<br>• `POST /api/productos` (Crear producto)<br>• `PUT /api/productos/{id}` (Editar producto)<br>• `PATCH /api/productos/{id}/stock` (Actualizar stock)<br>• `DELETE /api/productos/{id}` (Eliminar producto) |
| **Angelo** | **Microservicio 3: Movimientos, Auditoría y Alertas**<br>*(Puerto `8083` o módulo `/api/movimientos` y `/api/alertas`)* | • `GET /api/movimientos` (Historial completo de auditoría)<br>• `GET /api/movimientos/codigo/{ean}` (Movimientos por producto)<br>• `POST /api/movimientos` (Registrar entrada, salida, conteo o reposición)<br>• `GET /api/alertas/quiebres` (Listar productos con `stock <= stockMinimo`) |

---

### FASE 4: Integración de Retrofit en la App Móvil (Microservicios + API Externa Pública)
**Objetivo de la Fase 4:** Completar **`IE 3.1.2` (20%)** + **`IE 3.1.3` (5%)** conectando la app Android con Retrofit tanto a los microservicios propios como a una API externa pública.

* **Arquitectura *Offline-First* (Seguro Anti-Fallos para la Defensa):** Cada repositorio llama primero al endpoint de Retrofit y actualiza Room; si el servidor local no está levantado en ese instante, opera contra Room sin que la app se caiga jamás.

| Integrante | Tareas en la Fase 4 | Archivos que Crea o Modifica (Su Commit) |
| :--- | :--- | :--- |
| **Patricio** | **1. Configuración Base de Retrofit y Permiso de Red:**<br>Agregar dependencias `retrofit2`, `converter-gson` y `okhttp3` en `libs.versions.toml` y `app/build.gradle.kts`, y `<uses-permission android:name="android.permission.INTERNET" />` en `AndroidManifest.xml`.<br>**2. Cliente Retrofit de Usuarios y Tiendas:**<br>Crear `RetrofitClient.kt` y `UsuarioApiService.kt`, conectándolos a `UsuarioRepository.kt` y `TiendaRepository.kt`. | • `gradle/libs.versions.toml` y `app/build.gradle.kts`<br>• `app/src/main/AndroidManifest.xml`<br>• `data/remote/RetrofitClient.kt` *(Nuevo)*<br>• `data/remote/UsuarioApiService.kt` *(Nuevo)* |
| **Daniel** | **1. Integración Retrofit CRUD de Productos y Movimientos (`IE 3.1.2`):**<br>Crear `InventarioApiService.kt` con las interfaces `@GET`, `@POST`, `@PUT`, `@PATCH`, `@DELETE`.<br>**2. Sincronización en Repositorios:**<br>Actualizar `ProductoRepository.kt` y `MovimientoRepository.kt` para sincronizar el CRUD en tiempo real entre Retrofit y Room. | • `data/remote/InventarioApiService.kt` *(Nuevo)*<br>• `data/repository/ProductoRepository.kt`<br>• `data/repository/MovimientoRepository.kt` |
| **Angelo** | **1. Consumo de API Externa Pública vía Retrofit (`IE 3.1.3` — 5%):**<br>Crear `ExternalCurrencyApiService.kt` que consuma la API pública oficial **`https://mindicador.cl/api/dolar`**.<br>**2. Integración Visual en Dashboard y Detalle:**<br>Mostrar en `DashboardGerencialScreen.kt` y `DetalleProductoScreen.kt` el valor del Dólar Observado del día y el precio/valorización del stock convertido de **CLP a USD en tiempo real**. | • `data/remote/ExternalCurrencyApiService.kt` *(Nuevo)*<br>• `viewmodel/DashboardViewModel.kt`<br>• `ui/screens/gerencial/DashboardGerencialScreen.kt`<br>• `ui/screens/inventario/DetalleProductoScreen.kt` |

---

### FASE 5: Pruebas Unitarias (≥ 80% Lógica), Firma Digital APK (`.jks`) y Entrega Final
**Objetivo de la Fase 5:** Cumplir el 100% de **`IE 3.2.1` (10%)**, **`IE 3.3.1` (5%)** y **`IE 2.3.2` (10%)**.

| Integrante | Tareas en la Fase 5 | Archivos que Crea o Modifica (Su Commit) |
| :--- | :--- | :--- |
| **Patricio** | **1. Pruebas Unitarias de Auth y POO (`IE 3.2.1`):**<br>Configurar dependencias de test (`mockk`, `kotlinx-coroutines-test`) y crear `LoginViewModelTest.kt` y `PerfilAccesoTest.kt`.<br>**2. Firma Digital con `.jks` y Generación de APK (`IE 3.3.1`):**<br>Crear `app/keystore/multitienda-release.jks`, configurar `signingConfigs` en `app/build.gradle.kts` y dejar el ejecutable firmado `apk/multitienda-release-signed.apk` en el repositorio. | • `app/src/test/.../LoginViewModelTest.kt` *(Nuevo)*<br>• `app/src/test/.../PerfilAccesoTest.kt` *(Nuevo)*<br>• `app/keystore/multitienda-release.jks` *(Nuevo)*<br>• `apk/multitienda-release-signed.apk` *(Nuevo)*<br>• `app/build.gradle.kts` |
| **Daniel** | **1. Pruebas Unitarias de Catálogo, Ajuste e Historial (`IE 3.2.1`):**<br>Crear `ProductoViewModelTest.kt`, `AjusteViewModelTest.kt` e `HistorialViewModelTest.kt` usando **JUnit 4 + MockK**, probando validaciones de formulario, bloqueo de códigos duplicados, cálculo de entradas/salidas, bloqueo por stock insuficiente y conteo físico. | • `app/src/test/.../ProductoViewModelTest.kt` *(Nuevo)*<br>• `app/src/test/.../AjusteViewModelTest.kt` *(Nuevo)*<br>• `app/src/test/.../HistorialViewModelTest.kt` *(Nuevo)* |
| **Angelo** | **1. Pruebas Unitarias de Dashboard y Reposición (`IE 3.2.1`):**<br>Crear `DashboardViewModelTest.kt` y `ReposicionViewModelTest.kt` validando cálculos de KPIs, porcentaje de quiebre, conversión USD y órdenes de reposición.<br>**2. Documentación Final `README.md` y Guía EFT (`IE 2.3.2` y Pág. 5):**<br>Actualizar `README.md` con todos los puntos exigidos en la página 5 (endpoints propios y externos, ruta del `.jks` y APK firmado, instrucciones y tabla de commits por integrante). | • `app/src/test/.../DashboardViewModelTest.kt` *(Nuevo)*<br>• `app/src/test/.../ReposicionViewModelTest.kt` *(Nuevo)*<br>• `README.md`<br>• `GUIA_ESTUDIO_EQUIPO.md` |

---

## 3. ¿Cómo Empezamos Ahora Mismo?

Podemos ir ejecutando **Fase por Fase** aquí mismo:
1. Primero fusionamos `origin/fix/tiendas-y-logica` en `master`.
2. Luego desarrollamos la **Fase 1** completa (o creamos los commits/ramas de cada integrante en orden) y probamos que compile y funcione al 100%.
3. Avanzamos a la **Fase 2**, y así sucesivamente hasta la **Fase 5**.
