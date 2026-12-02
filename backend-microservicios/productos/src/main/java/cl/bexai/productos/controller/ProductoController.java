package cl.bexai.productos.controller;

import cl.bexai.productos.dto.StockRequest;
import cl.bexai.productos.model.Producto;
import cl.bexai.productos.service.ProductoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Microservicio 2: Catálogo de Productos e Inventario (Fase 3).
 * Base: http://localhost:8082/api/productos
 */
@RestController
@RequestMapping("/api/productos")
@CrossOrigin(origins = "*")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    // GET /api/productos -> listar catálogo completo
    @GetMapping
    public List<Producto> listar() {
        return service.listar();
    }

    // GET /api/productos/codigo/{ean} -> buscar por código de barras
    @GetMapping("/codigo/{ean}")
    public Producto porCodigo(@PathVariable String ean) {
        return service.obtenerPorCodigo(ean);
    }

    // GET /api/productos/{id} -> detalle por id
    @GetMapping("/{id}")
    public Producto porId(@PathVariable Long id) {
        return service.obtenerPorId(id);
    }

    // POST /api/productos -> crear producto
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Producto crear(@RequestBody Producto producto) {
        return service.crear(producto);
    }

    // PUT /api/productos/{id} -> editar producto
    @PutMapping("/{id}")
    public Producto actualizar(@PathVariable Long id, @RequestBody Producto producto) {
        return service.actualizar(id, producto);
    }

    // PATCH /api/productos/{id}/stock -> actualizar stock
    @PatchMapping("/{id}/stock")
    public Producto actualizarStock(@PathVariable Long id, @RequestBody StockRequest request) {
        return service.actualizarStock(id, request.stock());
    }

    // DELETE /api/productos/{id} -> eliminar producto
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
