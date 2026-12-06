package cl.bexai.productos.repository;

import cl.bexai.productos.model.BranchInventory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchInventoryRepository extends JpaRepository<BranchInventory, Long> {
    List<BranchInventory> findByBranch_IdOrderByProducto_NombreAsc(String branchId);
    List<BranchInventory> findByProducto_IdOrderByBranch_IdAsc(Long productoId);
    Optional<BranchInventory> findByProducto_IdAndBranch_Id(Long productoId, String branchId);
    boolean existsByProducto_Id(Long productoId);
    void deleteByProducto_Id(Long productoId);
}
