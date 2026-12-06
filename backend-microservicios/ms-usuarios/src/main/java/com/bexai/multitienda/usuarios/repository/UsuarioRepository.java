package com.bexai.multitienda.usuarios.repository;

import com.bexai.multitienda.usuarios.model.UsuarioEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<UsuarioEntity, Long> {

    Optional<UsuarioEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<UsuarioEntity> findByActivoTrueOrderByNombreAsc();

    long countByActivoTrueAndRolIgnoreCase(String rol);
}
