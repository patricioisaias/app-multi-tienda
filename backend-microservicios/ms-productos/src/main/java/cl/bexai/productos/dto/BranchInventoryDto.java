package cl.bexai.productos.dto;

import cl.bexai.productos.model.BranchInventory;

public record BranchInventoryDto(
        Long id,
        Long productoId,
        String codigoBarras,
        String nombreProducto,
        String marca,
        String categoria,
        Double precio,
        String imagenUrl,
        String sucursalId,
        String sucursalNombre,
        Integer stockActual,
        Integer stockMinimo,
        Long fechaActualizacion
) {
    public static BranchInventoryDto desdeEntidad(BranchInventory entity) {
        return new BranchInventoryDto(
                entity.getId(),
                entity.getProducto().getId(),
                entity.getProducto().getCodigoBarras(),
                entity.getProducto().getNombre(),
                entity.getProducto().getMarca(),
                entity.getProducto().getCategoria(),
                entity.getProducto().getPrecio(),
                entity.getProducto().getImagenUrl(),
                entity.getBranch().getId(),
                entity.getBranch().getNombre(),
                entity.getStockActual(),
                entity.getStockMinimo(),
                entity.getFechaActualizacion()
        );
    }
}
