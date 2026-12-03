package com.bexai.multitienda.usuarios.repository;

import com.bexai.multitienda.usuarios.model.TiendaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TiendaRepository extends JpaRepository<TiendaEntity, String> {

    List<TiendaEntity> findAllByOrderByIdAsc();

    long countByHabilitadaTrue();
}
