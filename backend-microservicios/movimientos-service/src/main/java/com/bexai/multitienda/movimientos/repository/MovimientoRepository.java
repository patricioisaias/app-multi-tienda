package com.bexai.multitienda.movimientos.repository;

import com.bexai.multitienda.movimientos.model.MovimientoEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoRepository extends JpaRepository<MovimientoEntity, Long> {

    List<MovimientoEntity> findAllByOrderByFechaMillisDesc();

    List<MovimientoEntity> findByCodigoBarrasOrderByFechaMillisDesc(String codigoBarras);
}

