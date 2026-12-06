package cl.bexai.productos.dto;

public record ActualizarStockSucursalRequest(
        Integer stockActual,
        Integer stockMinimo
) {
}
