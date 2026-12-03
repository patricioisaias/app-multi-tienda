package com.bexai.multitienda.movimientos.repository;

import com.bexai.multitienda.movimientos.model.ProductoAlertaEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductoAlertaRepository extends JpaRepository<ProductoAlertaEntity, Long> {

    Optional<ProductoAlertaEntity> findByCodigoBarras(String codigoBarras);

    @Query("SELECT p FROM ProductoAlertaEntity p WHERE p.stock <= p.stockMinimo ORDER BY p.stock ASC, p.nombre ASC")
    List<ProductoAlertaEntity> findProductosEnQuiebre();
}

