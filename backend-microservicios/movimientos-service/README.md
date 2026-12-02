# Microservicio 3: Movimientos, Auditoría y Alertas (`movimientos-service`)

> **Proyecto:** MultiTienda BexAI (`DSY1105`)  
> **Integrante responsable:** Angelo Ponce (Fase 3)  
> **Stack:** Spring Boot 3.5, Java 17, Spring Data JPA, H2 Database (persistente en disco)  
> **Puerto:** `8083`

## Cómo ejecutar el microservicio

Desde esta carpeta (`backend-microservicios/movimientos-service`):

```powershell
# Windows (usando el JDK integrado de Android Studio si JAVA_HOME no está en PATH)
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat bootRun
```

Para ejecutar las pruebas de integración del microservicio:

```powershell
.\gradlew.bat test
```

## Base de Datos Activa

- **Motor:** H2 SQL persistente en `./data/movimientosdb.mv.db`
- **Consola Web H2:** `http://localhost:8083/h2-console`
  - **JDBC URL:** `jdbc:h2:file:./data/movimientosdb`
  - **User:** `sa` | **Password:** *(vacío)*

## Endpoints REST

| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/movimientos` | Lista el historial completo de auditoría ordenado por fecha descendente |
| `GET` | `/api/movimientos/codigo/{ean}` | Lista los movimientos filtrados por código de barras EAN |
| `POST` | `/api/movimientos` | Registra una entrada, salida, conteo o reposición y actualiza stock |
| `DELETE` | `/api/movimientos/{id}` | Elimina un movimiento por ID |
| `GET` | `/api/alertas/quiebres` | Lista productos con `stock <= stockMinimo` (incluye `faltantes` y `nivelCriticidad`) |
| `GET` | `/api/alertas/resumen` | Devuelve KPIs consolidados para el Dashboard Gerencial |

### Ejemplo de prueba `POST /api/movimientos`

```json
{
  "codigoBarras": "7804443332221",
  "tipo": "Entrada / Reposición",
  "cantidad": 25,
  "motivo": "Reposición urgente por quiebre de stock",
  "tienda": "Bodega Pudahuel (Central)"
}
```

