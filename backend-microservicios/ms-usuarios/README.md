# ms-usuarios — Usuarios, Autenticación y Sucursales

Microservicio Spring Boot (Java 17 + JPA + H2) en el puerto **`8081`**.

- **BD local:** `jdbc:h2:file:./data/usuariosdb` (`sa` / sin clave) · Consola: `http://localhost:8081/h2-console`

## Cómo ejecutar y probar

```powershell
# Ejecutar servicio
.\gradlew.bat bootRun

# Ejecutar pruebas
.\gradlew.bat test
```

## Endpoints REST

### Usuarios y autenticación (`/api/usuarios`)
| Método | Ruta | Descripción |
| :---: | :--- | :--- |
| `GET` | `/api/usuarios` | Lista usuarios activos (`activo = true`) |
| `GET` | `/api/usuarios/{id}` | Obtiene un usuario por ID |
| `GET` | `/api/usuarios/email/{email}` | Busca un usuario por correo |
| `POST` | `/api/usuarios/login` | Autentica correo y contraseña (`403` si la cuenta está desactivada) |
| `POST` | `/api/usuarios/registro` | Crea un usuario nuevo (`Admin`) |
| `PUT` | `/api/usuarios/mi-perfil/{id}` | Actualiza datos propios manteniendo el rol inmutable |
| `PUT` | `/api/usuarios/recuperar` | Actualiza contraseña por correo |
| `PUT` | `/api/usuarios/{id}` | Edita usuario (impide auto-cambio de rol y modificaciones sin permiso Admin) |
| `DELETE` | `/api/usuarios/{id}` | Desactivación lógica (*soft delete*, impide auto-eliminarse o borrar el último Admin) |

### Sucursales (`/api/tiendas`)
| Método | Ruta | Descripción |
| :---: | :--- | :--- |
| `GET` | `/api/tiendas` | Lista sucursales (`T-01` a `T-04`) |
| `GET` | `/api/tiendas/{id}` | Obtiene sucursal por ID |
| `POST` | `/api/tiendas` | Crea una sucursal |
| `PUT` | `/api/tiendas/{id}` | Habilita o suspende una sucursal (impide suspender la última activa) |
| `DELETE` | `/api/tiendas/{id}` | Elimina una sucursal |
