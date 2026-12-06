package cl.bexai.productos.repository;

import cl.bexai.productos.model.Branch;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, String> {
    Optional<Branch> findByNombreIgnoreCase(String nombre);
}
