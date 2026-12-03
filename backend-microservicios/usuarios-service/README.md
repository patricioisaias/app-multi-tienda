# Microservicio 1: Usuarios, Autenticación y Sucursales (`usuarios-service`)

> **Integrante responsable:** Patricio Céspedes  
> **Puerto:** `8081`  
> **Tecnologías:** Spring Boot `3.5.7`, Java `17`, Spring Data JPA, Bean Validation, H2 Database persistente en archivo (`./data/usuariosdb`).

---

## Endpoints Expuestos

### 1. Usuarios y Autenticación (`/api/usuarios`)
| Método | Ruta | Descripción |
| :---: | :--- | :--- |
| `GET` | `/api/usuarios` | Lista todos los usuarios registrados |
| `GET` | `/api/usuarios/{id}` | Obtiene un usuario por su ID |
| `GET` | `/api/usuarios/email/{email}` | Busca un usuario por su correo electrónico |
| `POST` | `/api/usuarios/login` | Autentica correo y contraseña (`200 OK` o `401 Unauthorized`) |
| `POST` | `/api/usuarios/registro` | Crea un usuario nuevo en uno de los 4 roles (`201 Created` o `409 Conflict`) |
| `PUT` | `/api/usuarios/recuperar` | Actualiza la contraseña de un correo registrado |
| `PUT` | `/api/usuarios/{id}` | Modifica nombre, rol, puesto y contraseña opcional |
| `DELETE` | `/api/usuarios/{id}` | Elimina un usuario por ID |

### 2. Sucursales y Tiendas (`/api/tiendas`)
| Método | Ruta | Descripción |
| :---: | :--- | :--- |
| `GET` | `/api/tiendas` | Lista las sucursales/bodegas (`T-01` a `T-04`) con su estado `habilitada` |
| `GET` | `/api/tiendas/{id}` | Obtiene una tienda específica por ID |
| `POST` | `/api/tiendas` | Crea una nueva sucursal |
| `PUT` | `/api/tiendas/{id}` | Activa o suspende una tienda (bloquea desactivar la última tienda activa) |
| `DELETE` | `/api/tiendas/{id}` | Elimina una tienda por ID |

---

## Ejecución Local y Pruebas

Desde `backend-microservicios/usuarios-service`:

```powershell
# Ejecutar pruebas de integracion (MockMvc + H2 en memoria)
.\gradlew.bat test

# Levantar el microservicio en http://localhost:8081
.\gradlew.bat bootRun
```

* **Consola H2 en vivo:** `http://localhost:8081/h2-console`  
  * **JDBC URL:** `jdbc:h2:file:./data/usuariosdb`  
  * **User:** `sa` | **Password:** *(vacío)*
