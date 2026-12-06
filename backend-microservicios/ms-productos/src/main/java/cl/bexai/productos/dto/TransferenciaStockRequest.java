package cl.bexai.productos.dto;

public record TransferenciaStockRequest(
        Long productoId,
        String sucursalOrigenId,
        String sucursalDestinoId,
        Integer cantidad,
        String motivo
) {
}
