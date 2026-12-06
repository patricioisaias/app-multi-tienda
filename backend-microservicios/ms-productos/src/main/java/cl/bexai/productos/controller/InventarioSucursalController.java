package cl.bexai.productos.controller;

import cl.bexai.productos.dto.ActualizarStockSucursalRequest;
import cl.bexai.productos.dto.BranchInventoryDto;
import cl.bexai.productos.dto.TransferenciaStockRequest;
import cl.bexai.productos.model.Branch;
import cl.bexai.productos.service.BranchInventoryService;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Endpoints REST para inventario independiente por sucursal ([Branch] + [BranchInventory]).
 *
 * Autorización por rol (`X-User-Role`):
 * - Consulta: todos los roles autenticados.
 * - Modificación directa y transferencias: únicamente Encargado de Bodega o Administrador (403 a Operador/Gerencial).
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class InventarioSucursalController {

    private final BranchInventoryService service;

    public InventarioSucursalController(BranchInventoryService service) {
        this.service = service;
    }

    @GetMapping("/sucursales")
    public List<Branch> listarSucursales() {
        return service.listarSucursales();
    }

    @GetMapping("/inventario")
    public List<BranchInventoryDto> listarTodoInventario() {
        return service.listarTodo();
    }

    @GetMapping("/inventario/sucursal/{branchId}")
    public List<BranchInventoryDto> listarPorSucursal(@PathVariable String branchId) {
        return service.listarPorSucursal(branchId);
    }

    @GetMapping("/inventario/producto/{productoId}")
    public List<BranchInventoryDto> listarPorProducto(@PathVariable Long productoId) {
        return service.listarPorProducto(productoId);
    }

    @PutMapping("/inventario/sucursal/{branchId}/producto/{productoId}")
    public BranchInventoryDto actualizarStockEnSucursal(
            @PathVariable String branchId,
            @PathVariable Long productoId,
            @RequestBody ActualizarStockSucursalRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirBodegaOAdmin(rol);
        return service.actualizarStockEnSucursal(
                branchId,
                productoId,
                request.stockActual(),
                request.stockMinimo()
        );
    }

    @PostMapping("/inventario/transferencias")
    public List<BranchInventoryDto> transferirStock(
            @RequestBody TransferenciaStockRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirBodegaOAdmin(rol);
        return service.transferirStock(request);
    }

    private void exigirBodegaOAdmin(String rol) {
        if (rol == null || rol.isBlank()) {
            return;
        }
        String r = rol.trim().toLowerCase(Locale.ROOT);
        if (!r.contains("bodeg") && !r.contains("admin")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El rol '" + rol + "' no tiene autorización para modificar existencias directamente."
            );
        }
    }
}
