# Despliegue de MultiTienda en Render

Esta guía deja el backend de los **3 microservicios** en Render y el APK `release`
apuntando a esas URLs HTTPS. El build `debug` sigue usando el backend local sin
cambios.

## 1. Arquitectura del despliegue

| Servicio Render | Carpeta / Root Directory | Dockerfile | Perfil | Datos |
| :--- | :--- | :--- | :--- | :--- |
| `multitienda-usuarios` | `backend-microservicios/ms-usuarios` | `Dockerfile` | `render` | H2 en memoria |
| `multitienda-productos` | `backend-microservicios/ms-productos` | `Dockerfile` | `render` | H2 en memoria |
| `multitienda-movimientos` | `backend-microservicios/ms-movimientos` | `Dockerfile` | `render` | H2 en memoria |

Cada contenedor:

- Usa Java 17 y una build multi-stage (Gradle o Maven).
- Escucha en el puerto que Render inyecta con la variable `PORT`.
- Activa `SPRING_PROFILES_ACTIVE=render`.
- Usa H2 en memoria y vuelve a sembrar los datos de demostración al arrancar.
- Deshabilita la consola H2 en la nube.
- Ejecuta la JVM con `-XX:MaxRAMPercentage=75.0` para caber en el plan gratuito.

> **Importante:** el plan gratuito de Render duerme las instancias tras un periodo
> de inactividad. Al despertar, la primera petición puede tardar entre 30 y 60
> segundos. La app `release` ya usa timeouts de 30 s de conexión y 60 s de lectura.

## 2. Opción A: desplegar con el Blueprint `render.yaml`

En la raíz del repositorio está [`render.yaml`](../render.yaml). Render crea los
tres servicios automáticamente.

1. Sube la rama actual a GitHub (`feat/IntegracionRender` o `main`).
2. En Render: **New +** → **Blueprint**.
3. Conecta el repositorio y selecciona la rama que quieres desplegar.
4. Render detectará `render.yaml` y mostrará los 3 servicios con plan **Free**.
5. Pulsa **Apply** y espera a que los tres estados queden en **Live**.

Si los nombres `multitienda-usuarios`, `multitienda-productos` o
`multitienda-movimientos` ya están ocupados, Render pedirá otros nombres. En ese
caso anota las URLs reales y recompila el APK como se explica en la sección 5.

## 3. Opción B: crear los 3 Web Services manualmente

Repite estos pasos tres veces, cambiando el nombre y la carpeta:

1. Render: **New +** → **Web Service**.
2. Conecta el repositorio de GitHub.
3. Configura:

| Campo | ms-usuarios | ms-productos | ms-movimientos |
| :--- | :--- | :--- | :--- |
| **Name** | `multitienda-usuarios` | `multitienda-productos` | `multitienda-movimientos` |
| **Language / Runtime** | Docker | Docker | Docker |
| **Branch** | la rama a presentar | la rama a presentar | la rama a presentar |
| **Root Directory** | `backend-microservicios/ms-usuarios` | `backend-microservicios/ms-productos` | `backend-microservicios/ms-movimientos` |
| **Dockerfile Path** | `./Dockerfile` | `./Dockerfile` | `./Dockerfile` |
| **Plan** | Free | Free | Free |
| **Health Check Path** | `/api/usuarios` | `/api/productos` | `/api/movimientos` |

4. No es necesario definir `PORT`: Render la inyecta automáticamente.
5. La variable `SPRING_PROFILES_ACTIVE=render` ya está en cada Dockerfile. Si
   Render te pide configurarla manualmente, agrégala con valor `render`.
6. Pulsa **Create Web Service**.

## 4. Verificar que Render responde

Sustituye las URLs si tus servicios tienen otro nombre. En PowerShell:

```powershell
$usuarios   = "https://multitienda-usuarios.onrender.com"
$productos  = "https://multitienda-productos.onrender.com"
$movimientos = "https://multitienda-movimientos.onrender.com"

Invoke-RestMethod "$usuarios/api/usuarios" | Select-Object -First 1
Invoke-RestMethod "$productos/api/productos" | Select-Object -First 1
Invoke-RestMethod "$movimientos/api/movimientos" | Select-Object -First 1
```

También puedes probar el login de un usuario semilla:

```powershell
Invoke-RestMethod `
  -Method Post `
  -Uri "$usuarios/api/usuarios/login" `
  -ContentType "application/json" `
  -Body '{"email":"test1@bexai.cl","password":"1234"}'
```

Respuesta esperada: JSON con `email`, `nombre`, `puesto` y `rol`.

### Calentar los servicios antes de la presentación

Ejecuta una petición a cada servicio unos minutos antes de mostrar la app. Si no,
la primera acción del celular puede tardar por el arranque en frío de Render.

## 5. Recompilar el APK release con las URLs reales

El build `debug` usa automáticamente `10.0.2.2` o `127.0.0.1` con `adb reverse`.
El build `release` usa las URLs de Render compiladas en `BuildConfig`.

Por defecto se usan estas URLs:

```text
https://multitienda-usuarios.onrender.com/
https://multitienda-productos.onrender.com/
https://multitienda-movimientos.onrender.com/
```

Si tus servicios tienen otras URLs, recompila indicándolas. En PowerShell:

```powershell
$env:MULTITIENDA_USUARIOS_URL   = "https://TU-SERVICIO-USUARIOS.onrender.com"
$env:MULTITIENDA_PRODUCTOS_URL  = "https://TU-SERVICIO-PRODUCTOS.onrender.com"
$env:MULTITIENDA_MOVIMIENTOS_URL = "https://TU-SERVICIO-MOVIMIENTOS.onrender.com"

.\gradlew.bat :app:assembleRelease

Copy-Item `
  "app\build\outputs\apk\release\app-release.apk" `
  "apk\multitienda-release-signed.apk" `
  -Force
```

También puedes usar propiedades de Gradle:

```powershell
.\gradlew.bat :app:assembleRelease `
  -PMULTITIENDA_USUARIOS_URL=https://TU-SERVICIO-USUARIOS.onrender.com `
  -PMULTITIENDA_PRODUCTOS_URL=https://TU-SERVICIO-PRODUCTOS.onrender.com `
  -PMULTITIENDA_MOVIMIENTOS_URL=https://TU-SERVICIO-MOVIMIENTOS.onrender.com
```

El script normaliza la barra final automáticamente. Puedes verificar los valores
generados en:

```text
app/build/generated/source/buildConfig/release/com/example/multitienda/BuildConfig.java
```

Debe contener `DEBUG = false` y las tres constantes `BACKEND_*_URL`.

## 6. Instalar y probar el APK en el celular

1. Desinstala una versión anterior si cambió la firma o el modo de backend.
2. Instala `apk/multitienda-release-signed.apk`.
3. Abre la app y verifica:
   - Login con `test1@bexai.cl` / `1234`.
   - Catálogo con productos sembrados.
   - Un movimiento de entrada o salida.
   - Dashboard con dólar observado.
4. Si el login falla, abre la URL de Render en el navegador del celular y
   confirma que responde antes de volver a probar la app.

## 7. Modo local para el PC

Para la demo local no hay que cambiar nada: compila `debug` y levanta los
microservicios con `backend-microservicios/iniciar-microservicios.bat`.

```powershell
.\gradlew.bat :app:installDebug
```

- Emulador: `http://10.0.2.2:8081`, `8082`, `8083`.
- Celular por USB con `adb reverse`: `http://127.0.0.1:8081`, `8082`, `8083`.

## 8. Problemas frecuentes en Render

| Síntoma | Causa probable | Solución |
| :--- | :--- | :--- |
| El deploy falla descargando Gradle/Maven | Corte de red temporal en Render | Pulsa **Manual Deploy** → **Clear build cache & deploy**. |
| Estado `Live` pero la app no conecta | URL distinta por nombre ocupado | Recompila el APK con las URLs reales (sección 5). |
| `502 Bad Gateway` al abrir | Servicio dormido o aún arrancando | Espera 30-60 s y vuelve a intentar. |
| El servicio se reinicia por memoria | JVM con poca RAM | Mantén `MaxRAMPercentage=75.0` o baja a `60.0` en el Dockerfile. |
| Los datos desaparecen | H2 en memoria y plan gratuito | Es esperado; vuelve a sembrar reiniciando el servicio. |
| La app release sigue yendo a local | Se instaló un APK debug o viejo | Genera e instala `assembleRelease` con las URLs correctas. |
| Health check falla | Ruta incorrecta o error de arranque | Revisa **Logs** y usa `/api/usuarios`, `/api/productos` o `/api/movimientos`. |

## 9. Checklist antes de presentar

- [ ] Los 3 servicios Render están en estado **Live**.
- [ ] Los 3 endpoints GET responden JSON.
- [ ] El login de prueba responde correctamente.
- [ ] El APK release fue recompilado con las URLs reales.
- [ ] El APK está instalado en el celular y el login funciona.
- [ ] Los servicios fueron “despertados” antes de la demo.
- [ ] Existe un plan B: backend local + APK debug si falla la red del lugar.
