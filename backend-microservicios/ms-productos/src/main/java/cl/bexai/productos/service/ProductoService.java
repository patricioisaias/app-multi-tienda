package cl.bexai.productos.service;

import cl.bexai.productos.model.Producto;
import cl.bexai.productos.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
    }

    public List<Producto> listar() {
        return repository.findAll();
    }

    public Producto obtenerPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Producto no encontrado: " + id));
    }

    public Producto obtenerPorCodigo(String ean) {
        return repository.findByCodigoBarras(ean)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Producto no encontrado con código: " + ean));
    }

    public Producto crear(Producto producto) {
        if (producto.getCodigoBarras() == null || producto.getCodigoBarras().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código de barras es obligatorio");
        }
        if (repository.findByCodigoBarras(producto.getCodigoBarras()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un producto con el código " + producto.getCodigoBarras());
        }
        producto.setId(null);
        return repository.save(producto);
    }

    public Producto actualizar(Long id, Producto datos) {
        Producto actual = obtenerPorId(id);
        actual.setCodigoBarras(datos.getCodigoBarras());
        actual.setNombre(datos.getNombre());
        actual.setCategoria(datos.getCategoria());
        actual.setPrecio(datos.getPrecio());
        actual.setStock(datos.getStock());
        actual.setStockMinimo(datos.getStockMinimo());
        if (datos.getSucursal() != null && !datos.getSucursal().isBlank()) {
            actual.setSucursal(datos.getSucursal());
        }
        return repository.save(actual);
    }

    public Producto actualizarStock(Long id, Integer nuevoStock) {
        if (nuevoStock == null || nuevoStock < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El stock debe ser un número mayor o igual a 0");
        }
        Producto actual = obtenerPorId(id);
        actual.setStock(nuevoStock);
        return repository.save(actual);
    }

    public void eliminar(Long id) {
        Producto actual = obtenerPorId(id);
        repository.delete(actual);
    }
}
