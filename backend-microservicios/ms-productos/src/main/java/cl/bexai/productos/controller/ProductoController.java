package cl.bexai.productos.controller;

import cl.bexai.productos.dto.StockRequest;
import cl.bexai.productos.model.Producto;
import cl.bexai.productos.service.ProductoImagenService;
import cl.bexai.productos.service.ProductoService;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Microservicio 2: Catálogo de Productos e Inventario.
 * Incluye validación de autorización por rol mediante el encabezado X-User-Role:
 * - Modificación directa de stock (PATCH): solo Encargado de Bodega o Administrador.
 * - CRUD maestro (POST/PUT/DELETE): solo Administrador.
 */
@RestController
@RequestMapping("/api/productos")
@CrossOrigin(origins = "*")
public class ProductoController {

    private final ProductoService service;
    private final ProductoImagenService imagenService;

    public ProductoController(ProductoService service, ProductoImagenService imagenService) {
        this.service = service;
        this.imagenService = imagenService;
    }

    @GetMapping
    public List<Producto> listar() {
        return service.listar();
    }

    @GetMapping("/codigo/{ean}")
    public Producto porCodigo(@PathVariable String ean) {
        return service.obtenerPorCodigo(ean);
    }

    @GetMapping("/{id}")
    public Producto porId(@PathVariable Long id) {
        return service.obtenerPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Producto crear(
            @RequestBody Producto producto,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        return service.crear(producto);
    }

    @PutMapping("/{id}")
    public Producto actualizar(
            @PathVariable Long id,
            @RequestBody Producto producto,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        return service.actualizar(id, producto);
    }

    @PatchMapping("/{id}/stock")
    public Producto actualizarStock(
            @PathVariable Long id,
            @RequestBody StockRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirBodegaOAdmin(rol);
        return service.actualizarStock(id, request.stock());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        service.eliminar(id);
    }

    @PostMapping(value = "/imagenes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> subirImagen(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        String nombreArchivo = imagenService.guardarImagen(archivo);
        return Map.of(
                "nombreArchivo", nombreArchivo,
                "imagenUrl", ProductoImagenService.PREFIJO_URL + nombreArchivo
        );
    }

    @GetMapping("/imagenes/{nombreArchivo}")
    public ResponseEntity<Resource> obtenerImagen(@PathVariable String nombreArchivo) {
        Resource recurso = imagenService.cargarImagen(nombreArchivo);
        return ResponseEntity.ok()
                .contentType(imagenService.resolverMediaType(nombreArchivo))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS))
                .body(recurso);
    }

    @DeleteMapping("/{id}/imagen")
    public Producto eliminarImagenProducto(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        return service.actualizarImagen(id, null);
    }

    private void exigirBodegaOAdmin(String rol) {
        if (rol == null || rol.isBlank()) {
            return;
        }
        String r = rol.trim().toLowerCase();
        if (!r.contains("bodeg") && !r.contains("admin")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El rol '" + rol + "' no tiene autorización para modificar stock directamente."
            );
        }
    }

    private void exigirAdmin(String rol) {
        if (rol == null || rol.isBlank()) {
            return;
        }
        if (!rol.trim().toLowerCase().contains("admin")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el rol Administrador puede crear, editar o eliminar productos del catálogo."
            );
        }
    }
}
