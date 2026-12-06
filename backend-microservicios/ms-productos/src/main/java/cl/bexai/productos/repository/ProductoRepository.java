package cl.bexai.productos.repository;

import cl.bexai.productos.model.Producto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    Optional<Producto> findByCodigoBarras(String codigoBarras);
    boolean existsByCodigoBarras(String codigoBarras);
    long countByCategoriaIgnoreCase(String categoria);
    List<Producto> findByCategoriaIgnoreCase(String categoria);
}
