# Documentación Técnica — Actualización Funcional, UX/UI y API Externa

> **Proyecto:** MultiTienda BexAI (`DSY1105`)  
> **Arquitectura:** Jetpack Compose + Material 3 + MVVM + Repository Pattern (*Offline-First*) + Room 3 + Retrofit 2

---

## 1. Investigación: ¿Por qué aparecía `"Operador de Terreno (Nivel 1)"`?

* **Dónde se define:** En [`modelo/PerfilAcceso.kt`](../app/src/main/java/com/example/multitienda/modelo/PerfilAcceso.kt), la clase base abstracta `PerfilAcceso` declara tres atributos de dominio:
  * `codigoRol` (`"Operador"`, `"Bodega"`, `"Admin"`, `"Gerencial"`)
  * `tituloPuesto` (`"Operador de Terreno"`, `"Encargado de Bodega"`, `"Administrador"`, `"Gerencial"`)
  * `nivelAcceso: Int` (`1` = Operador, `2` = Bodega, `3` = Admin, `4` = Gerencial)
* **Qué significa:** `nivelAcceso` es una **clasificación numérica interna de jerarquía de permisos** dentro de la jerarquía POO (`IE 1.3.1`), pensada para ordenamiento interno y pruebas unitarias.
* **Decisión aplicada:** Se conserva `nivelAcceso` internamente en `PerfilAcceso` para preservar el modelo POO y las pruebas existentes, pero se eliminó toda etiqueta `(Nivel X)` / `Nivel de Acceso X` de la interfaz de usuario (`MenuPrincipalScreen`, `PerfilUsuarioScreen`, `AdminUsuariosScreen`, `RegistroUsuarioScreen` y `EditarPerfilScreen`), mostrando únicamente el cargo legible (`perfil.tituloPuesto`).

---

## 2. Evaluación del Menú de Inventario (`Conteo Físico` vs `Consultar Stock Disponible`)

* **Hallazgo de auditoría:** En `AppNavigation.kt`, tanto `onNavigateToConteo` como `onNavigateToCatalogo` navegaban exactamente a la misma ruta (`InventarioRoutes.CATALOGO`), mostrando la misma pantalla y el mismo flujo para el Operador. Además, el Operador ya dispone de **"Solicitar Movimiento"** (con el tipo `"Ajuste / Conteo"`) y **"Consultar Stock Disponible"** (que permite seleccionar cualquier producto para solicitar un conteo físico).
* **Decisión aplicada:**
  * Se eliminó el botón redundante `"Conteo Físico"` del menú del Operador en `MenuPrincipalScreen.kt`.
  * Se mantuvo la ruta `InventarioRoutes.CONTEO` para el flujo desde `DetalleProductoScreen` del Operador.
  * Se renombró `"Solicitar Reposición"` por **`"Alertas de Reposición"`**, conservando intacta su navegación hacia `AlertasQuiebreScreen` → `DeclararReposicionScreen`.

---

## 3. Flujo de Modificación Directa de Stock (Encargado de Bodega)

* **Problema anterior:** Al seleccionar un producto dentro de `"Stock Disponible"`, el Encargado de Bodega era derivado a `DetalleProductoScreen` → `ConteoFisicoScreen`.
* **Solución implementada:**
  * Se agregó `puedeModificarStockDirecto()` en `PerfilAcceso` (sobrescrito como `true` en `PerfilBodega`).
  * En `InventarioNavigation.kt`, cuando un Encargado de Bodega selecciona un producto en `"Stock Disponible"` (o desde `"Control de Diferencias"`), navega directamente a **`ModificarStockScreen.kt`** (`inventario/modificar_stock/{id}`).
  * La pantalla muestra la ficha completa del producto (`ProductoInfoCard`), permite elegir entre **Nuevo stock exacto**, **Sumar (+)** o **Restar (-)**, muestra una vista previa en tiempo real del cambio, aplica todas las validaciones de negocio (no permitir stock negativo ni salidas mayores al disponible) y exige **confirmación mediante `AlertDialog`** antes de guardar en Room, `ms-productos` y registrar el movimiento `ACREDITADO` en `movimientos` / `ms-movimientos`.

---

## 4. Sistema de Diseño Unificado (Material 3)

Se centralizó el lenguaje visual minimalista en:
* **`ui/theme/DesignTokens.kt`**: espaciados (`BexSpacing`), radios (`BexShapes`) y dimensiones táctiles (`BexDimensions`: altura de botón `52.dp`, objetivo táctil `>= 48.dp`).
* **`ui/theme/Color.kt` y `Theme.kt`**: paleta corporativa coherente (primario `#0F4C81`, secundario teal `#0F766E`, advertencia ámbar `#B45309`, éxito `#15803D`, error `#DC2626`, fondo limpio `#F6F8FB` y tarjetas blancas `#FFFFFF` con borde sutil).
* **`ui/theme/Type.kt`**: escala tipográfica completa para móvil.
* **`ui/components/BexUiComponents.kt`**: componentes reutilizables `BexTopBar`, `BexCard`, `BexSectionHeader`, `BexStatusBadge`, `BexInfoRow`, `BexEmptyState`, `BexActionCard` y `ProductoInfoCard`.

---

## 5. Integración Real de API Externa: Open Food Facts API v2

### ¿Por qué Open Food Facts?
Es la base de datos pública y colaborativa más grande de productos de consumo masivo indexados por código de barras (`EAN-13` / `UPC`). Encaja directamente con el dominio de **inventario, bodega y escaneo de códigos**, es **gratuita**, **no requiere API Key ni autenticación** y responde **JSON real sobre HTTPS**.

### Endpoint Consumido
```http
GET https://world.openfoodfacts.org/api/v2/product/{barcode}.json?fields=code,product_name,product_name_es,brands,categories,quantity
User-Agent: MultiTiendaBexAI-Android/1.0 (DSY1105-DuocUC)
```

### Arquitectura de la Integración
1. **Capa remota (`data/remote/OpenFoodFactsApiService.kt` + `RetrofitClient.kt`):**
   * Reutiliza el stack existente (`Retrofit 2 + Gson + OkHttp`) sin añadir dependencias nuevas.
   * Define los DTOs `OpenFoodFactsResponseDto` y `OpenFoodFactsProductDto`.
2. **Capa de datos (`data/repository/ProductoExternoRepository.kt`):**
   * Ejecuta la solicitud en `Dispatchers.IO`, interpreta el JSON, normaliza nombre, marca, categoría principal y unidad/presentación (`quantity`).
   * Expone el contrato explícito `ResultadoProductoExterno` (`Inactivo`, `Cargando`, `Encontrado`, `NoEncontrado`, `Error`) manejando códigos HTTP `404`, errores HTTP inesperados, `IOException` (sin conexión/timeout) y errores de parseo.
3. **Capa de interfaz donde aporta valor real:**
   * **`ResultadoScannerScreen.kt`:** Al escanear un código no registrado localmente, consulta automáticamente Open Food Facts y muestra la ficha externa real (Nombre, Marca, Categoría, Unidad/Contenido), con estados de carga, error y botón **Reintentar**. También permite contrastar productos existentes con un toque.
   * **`CrearProductoScreen.kt` + `ProductoFormulario.kt` (Admin):** Permite escanear o escribir un código de barras y pulsar **"Autocompletar desde Open Food Facts"** para rellenar automáticamente el nombre y categoría del nuevo producto desde la API externa.

*(Nota: se mantiene intacta la integración existente de `mindicador.cl/api/dolar` en `ExternalCurrencyApiService.kt` para preservar compatibilidad con el resto del proyecto y sus pruebas).*
