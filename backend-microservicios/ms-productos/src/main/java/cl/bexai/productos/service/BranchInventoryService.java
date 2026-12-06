package cl.bexai.productos.service;

import cl.bexai.productos.dto.BranchInventoryDto;
import cl.bexai.productos.dto.TransferenciaStockRequest;
import cl.bexai.productos.model.Branch;
import cl.bexai.productos.model.BranchInventory;
import cl.bexai.productos.model.Producto;
import cl.bexai.productos.repository.BranchInventoryRepository;
import cl.bexai.productos.repository.BranchRepository;
import cl.bexai.productos.repository.ProductoRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Servicio de inventario independiente por sucursal ([BranchInventory]).
 *
 * Garantiza que cada combinación (producto, sucursal) tenga existencias y stock mínimo propios,
 * sin alterar otras sucursales al modificar o transferir existencias.
 */
@Service
public class BranchInventoryService {

    public static final String ID_PUDAHUEL = "T-01";
    public static final String ID_SANTIAGO = "T-02";
    public static final String ID_PROVIDENCIA = "T-03";
    public static final String ID_SUR = "T-04";

    private final BranchRepository branchRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final ProductoRepository productoRepository;

    public BranchInventoryService(
            BranchRepository branchRepository,
            BranchInventoryRepository inventoryRepository,
            ProductoRepository productoRepository
    ) {
        this.branchRepository = branchRepository;
        this.inventoryRepository = inventoryRepository;
        this.productoRepository = productoRepository;
    }

    public List<Branch> listarSucursales() {
        asegurarSucursalesBase();
        return branchRepository.findAll();
    }

    public List<BranchInventoryDto> listarTodo() {
        return inventoryRepository.findAll()
                .stream()
                .map(BranchInventoryDto::desdeEntidad)
                .toList();
    }

    public List<BranchInventoryDto> listarPorSucursal(String branchIdOrName) {
        String branchId = resolverBranchId(branchIdOrName);
        return inventoryRepository.findByBranch_IdOrderByProducto_NombreAsc(branchId)
                .stream()
                .map(BranchInventoryDto::desdeEntidad)
                .toList();
    }

    public List<BranchInventoryDto> listarPorProducto(Long productoId) {
        if (!productoRepository.existsById(productoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado: " + productoId);
        }
        return inventoryRepository.findByProducto_IdOrderByBranch_IdAsc(productoId)
                .stream()
                .map(BranchInventoryDto::desdeEntidad)
                .toList();
    }

    /**
     * Actualiza o crea las existencias EXCLUSIVAMENTE para la combinación (productoId, branchId).
     * Jamás altera el stock de otras sucursales.
     */
    @Transactional
    public BranchInventoryDto actualizarStockEnSucursal(
            String branchIdOrName,
            Long productoId,
            Integer stockActual,
            Integer stockMinimo
    ) {
        if (stockActual == null || stockActual < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El stock actual debe ser un número mayor o igual a 0."
            );
        }
        if (stockMinimo != null && stockMinimo < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El stock mínimo debe ser mayor o igual a 0."
            );
        }

        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Producto no encontrado: " + productoId));
        Branch branch = obtenerOResolverBranch(branchIdOrName);

        BranchInventory registro = inventoryRepository
                .findByProducto_IdAndBranch_Id(producto.getId(), branch.getId())
                .orElseGet(() -> new BranchInventory(
                        producto,
                        branch,
                        stockActual,
                        stockMinimo != null ? stockMinimo : producto.getStockMinimo()
                ));

        registro.setStockActual(stockActual);
        if (stockMinimo != null) {
            registro.setStockMinimo(stockMinimo);
        }
        registro.setFechaActualizacion(System.currentTimeMillis());

        BranchInventory guardado = inventoryRepository.save(registro);
        return BranchInventoryDto.desdeEntidad(guardado);
    }

    /**
     * Transfiere existencias de un producto desde una sucursal origen a una sucursal destino
     * en una sola transacción atómica sin afectar terceras sucursales.
     */
    @Transactional
    public List<BranchInventoryDto> transferirStock(TransferenciaStockRequest request) {
        if (request == null || request.productoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe indicar el producto a transferir.");
        }
        if (request.cantidad() == null || request.cantidad() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad a transferir debe ser mayor a 0.");
        }

        Branch origen = obtenerOResolverBranch(request.sucursalOrigenId());
        Branch destino = obtenerOResolverBranch(request.sucursalDestinoId());
        if (origen.getId().equals(destino.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La sucursal de origen y destino deben ser diferentes."
            );
        }

        Producto producto = productoRepository.findById(request.productoId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Producto no encontrado: " + request.productoId()));

        BranchInventory invOrigen = inventoryRepository
                .findByProducto_IdAndBranch_Id(producto.getId(), origen.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El producto no tiene inventario registrado en " + origen.getNombre()
                ));

        if (request.cantidad() > invOrigen.getStockActual()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Stock insuficiente en " + origen.getNombre()
                            + " (disponible: " + invOrigen.getStockActual() + ")"
            );
        }

        long ahora = System.currentTimeMillis();
        invOrigen.setStockActual(invOrigen.getStockActual() - request.cantidad());
        invOrigen.setFechaActualizacion(ahora);
        BranchInventory origenGuardado = inventoryRepository.save(invOrigen);

        BranchInventory invDestino = inventoryRepository
                .findByProducto_IdAndBranch_Id(producto.getId(), destino.getId())
                .orElseGet(() -> new BranchInventory(producto, destino, 0, invOrigen.getStockMinimo()));
        invDestino.setStockActual(invDestino.getStockActual() + request.cantidad());
        invDestino.setFechaActualizacion(ahora);
        BranchInventory destinoGuardado = inventoryRepository.save(invDestino);

        return List.of(
                BranchInventoryDto.desdeEntidad(origenGuardado),
                BranchInventoryDto.desdeEntidad(destinoGuardado)
        );
    }

    /**
     * Migración y reconciliación segura para datos heredados:
     * - Crea las sucursales oficiales si faltan.
     * - Si un producto aún no tiene ningún registro en `branch_inventory`, crea exactamente 1
     *   registro en la sucursal que tenía asignada originalmente (sin inventar stock para otras).
     */
    @Transactional
    public void asegurarSucursalesYReconciliar() {
        asegurarSucursalesBase();
        for (Producto prod : productoRepository.findAll()) {
            if (!inventoryRepository.existsByProducto_Id(prod.getId())) {
                Branch branchOriginal = obtenerOResolverBranch(prod.getSucursal());
                BranchInventory registro = new BranchInventory(
                        prod,
                        branchOriginal,
                        prod.getStock() != null ? prod.getStock() : 0,
                        prod.getStockMinimo() != null ? prod.getStockMinimo() : 5
                );
                inventoryRepository.save(registro);
            }
        }
    }

    public void asegurarSucursalesBase() {
        List<Branch> base = List.of(
                new Branch(ID_PUDAHUEL, "Bodega Pudahuel (Central)", "Parque Enea #1240", "Bodega Principal", true),
                new Branch(ID_SANTIAGO, "Sucursal Santiago Centro", "Av. Libertador B. O'Higgins #450", "Tienda Retail", true),
                new Branch(ID_PROVIDENCIA, "Tienda Providencia", "Av. Providencia #1890", "Tienda Retail", true),
                new Branch(ID_SUR, "Bodega Logística Sur", "Camino Nos #500, San Bernardo", "Bodega Satélite", true)
        );
        for (Branch b : base) {
            if (!branchRepository.existsById(b.getId())) {
                branchRepository.save(b);
            }
        }
    }

    public Branch obtenerOResolverBranch(String branchIdOrName) {
        asegurarSucursalesBase();
        String branchId = resolverBranchId(branchIdOrName);
        return branchRepository.findById(branchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sucursal no encontrada: " + branchIdOrName));
    }

    public String resolverBranchId(String valor) {
        if (valor == null || valor.isBlank()) {
            return ID_PUDAHUEL;
        }
        String limpio = valor.trim();
        if (branchRepository.existsById(limpio)) {
            return limpio;
        }
        return branchRepository.findByNombreIgnoreCase(limpio)
                .map(Branch::getId)
                .orElseGet(() -> {
                    String lower = limpio.toLowerCase(Locale.ROOT);
                    if (lower.contains("santiago") || lower.equals("t-02")) return ID_SANTIAGO;
                    if (lower.contains("providencia") || lower.equals("t-03")) return ID_PROVIDENCIA;
                    if (lower.contains("sur") || lower.contains("bernardo") || lower.equals("t-04")) return ID_SUR;
                    return ID_PUDAHUEL;
                });
    }
}
