package cl.bexai.productos.service;

import cl.bexai.productos.model.Categoria;
import cl.bexai.productos.model.Producto;
import cl.bexai.productos.repository.CategoriaRepository;
import cl.bexai.productos.repository.ProductoRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    public List<Categoria> listar() {
        return categoriaRepository.findAllByOrderByNombreAsc();
    }

    @Transactional
    public Categoria crear(Categoria categoria) {
        String nombre = categoria.getNombre() == null ? "" : categoria.getNombre().trim();
        if (nombre.length() < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre de categoría debe tener al menos 2 caracteres");
        }
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe la categoría '" + nombre + "'");
        }
        return categoriaRepository.save(new Categoria(nombre, categoria.getDescripcion()));
    }

    @Transactional
    public Categoria actualizar(Long id, Categoria datos) {
        Categoria actual = categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada: " + id));
        String nuevoNombre = datos.getNombre() == null ? "" : datos.getNombre().trim();
        if (nuevoNombre.length() < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre de categoría debe tener al menos 2 caracteres");
        }
        categoriaRepository.findByNombreIgnoreCase(nuevoNombre).ifPresent(existente -> {
            if (!existente.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe otra categoría llamada '" + nuevoNombre + "'");
            }
        });

        String nombreAnterior = actual.getNombre();
        actual.setNombre(nuevoNombre);
        actual.setDescripcion(datos.getDescripcion());
        Categoria guardada = categoriaRepository.save(actual);

        if (!nombreAnterior.equals(nuevoNombre)) {
            List<Producto> afectados = productoRepository.findByCategoriaIgnoreCase(nombreAnterior);
            afectados.forEach(p -> p.setCategoria(nuevoNombre));
            productoRepository.saveAll(afectados);
        }
        return guardada;
    }

    @Transactional
    public void eliminar(Long id, String reasignarA) {
        Categoria actual = categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada: " + id));

        long enUso = productoRepository.countByCategoriaIgnoreCase(actual.getNombre());
        if (enUso > 0) {
            if (reasignarA == null || reasignarA.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No se puede eliminar la categoría '" + actual.getNombre() + "' porque tiene " + enUso + " producto(s) asociado(s)."
                );
            }
            Categoria destino = categoriaRepository.findByNombreIgnoreCase(reasignarA.trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoría destino no válida"));
            if (destino.getId().equals(actual.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría destino debe ser distinta a la eliminada");
            }
            List<Producto> afectados = productoRepository.findByCategoriaIgnoreCase(actual.getNombre());
            afectados.forEach(p -> p.setCategoria(destino.getNombre()));
            productoRepository.saveAll(afectados);
        }

        categoriaRepository.delete(actual);
    }
}
