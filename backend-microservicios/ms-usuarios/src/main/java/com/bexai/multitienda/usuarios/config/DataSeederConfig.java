package com.bexai.multitienda.usuarios.config;

import com.bexai.multitienda.usuarios.model.TiendaEntity;
import com.bexai.multitienda.usuarios.model.UsuarioEntity;
import com.bexai.multitienda.usuarios.repository.TiendaRepository;
import com.bexai.multitienda.usuarios.repository.UsuarioRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeederConfig {

    @Bean
    CommandLineRunner inicializarDatos(UsuarioRepository usuarioRepository, TiendaRepository tiendaRepository) {
        return args -> {
            if (usuarioRepository.count() == 0) {
                usuarioRepository.saveAll(List.of(
                        new UsuarioEntity("test1@bexai.cl", "Patricio Céspedes", "Operador de Terreno", "Operador", "1234"),
                        new UsuarioEntity("test2@bexai.cl", "Daniel Aedo", "Encargado de Bodega", "Bodega", "1234"),
                        new UsuarioEntity("test3@bexai.cl", "Angelo Ponce", "Gerencial", "Gerencial", "1234"),
                        new UsuarioEntity("test4@bexai.cl", "Sofía Morales", "Auditor de Calidad", "Auditor", "1234"),
                        new UsuarioEntity("operador@bexai.cl", "Patricio Céspedes", "Operador de Terreno", "Operador", "1234"),
                        new UsuarioEntity("bodega@bexai.cl", "Daniel Aedo", "Encargado de Bodega", "Bodega", "1234"),
                        new UsuarioEntity("gerente@bexai.cl", "Angelo Ponce", "Gerencial", "Gerencial", "1234"),
                        new UsuarioEntity("auditor@bexai.cl", "Sofía Morales", "Auditor de Calidad", "Auditor", "1234")
                ));
            }

            if (tiendaRepository.count() == 0) {
                tiendaRepository.saveAll(List.of(
                        new TiendaEntity("T-01", "Bodega Pudahuel (Central)", "Parque Enea #1240", "Bodega Principal", true),
                        new TiendaEntity("T-02", "Sucursal Santiago Centro", "Av. Libertador B. O'Higgins #450", "Tienda Retail", true),
                        new TiendaEntity("T-03", "Tienda Providencia", "Av. Providencia #1890", "Tienda Retail", true),
                        new TiendaEntity("T-04", "Bodega Logística Sur", "Camino Nos #500, San Bernardo", "Bodega Satélite", true)
                ));
            }
        };
    }
}
