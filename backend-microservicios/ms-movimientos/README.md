# ms-movimientos — Movimientos, Auditoría y Alertas

Microservicio Spring Boot (Java 17 + JPA + H2) en el puerto **`8083`**.

- **BD local:** `jdbc:h2:file:./data/movimientosdb` (`sa` / sin clave) · Consola: `http://localhost:8083/h2-console`

## Cómo ejecutar y probar

```powershell
# Ejecutar servicio
.\gradlew.bat bootRun

# Ejecutar pruebas
.\gradlew.bat test
```

## Endpoints REST

| Método | Ruta | Descripción |
| :---: | :--- | :--- |
| `GET` | `/api/movimientos` | Lista el historial completo de auditoría ordenado por fecha descendente |
| `GET` | `/api/movimientos/codigo/{ean}` | Lista movimientos filtrados por código de barras |
| `POST` | `/api/movimientos` | Registra un movimiento con auditoría (`productoNombre`, `stockAnterior`, `stockNuevo`, `diferencia`, `solicitante`, `aprobadoPor`, `tienda`, `motivo`, `estado`) |
| `PATCH` | `/api/movimientos/{id}/estado` | Resuelve una solicitud pendiente (`ACREDITADO` o `RECHAZADO`) |
| `DELETE` | `/api/movimientos/{id}` | Elimina un movimiento por ID |
| `GET` | `/api/alertas/quiebres` | Lista productos con stock bajo el mínimo |
| `GET` | `/api/alertas/resumen` | Resumen de alertas para consumo externo |
