package com.bexai.multitienda.movimientos.config;

import com.bexai.multitienda.movimientos.model.MovimientoEntity;
import com.bexai.multitienda.movimientos.model.ProductoAlertaEntity;
import com.bexai.multitienda.movimientos.repository.MovimientoRepository;
import com.bexai.multitienda.movimientos.repository.ProductoAlertaRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeederConfig {

    @Bean
    CommandLineRunner inicializarDatosBase(
            ProductoAlertaRepository productoRepository,
            MovimientoRepository movimientoRepository
    ) {
        return args -> {
            if (productoRepository.count() == 0) {
                productoRepository.saveAll(List.of(
                        new ProductoAlertaEntity("7801234567890", "Leche Entera 1L", "Lácteos", 1290.0, 24, 10),
                        new ProductoAlertaEntity("7809876543210", "Arroz Grado 1 1kg", "Abarrotes", 1590.0, 8, 12),
                        new ProductoAlertaEntity("7801112223334", "Aceite Vegetal 900ml", "Abarrotes", 2490.0, 3, 6),
                        new ProductoAlertaEntity("7805556667778", "Detergente 3kg", "Limpieza", 7990.0, 15, 5),
                        new ProductoAlertaEntity("7804443332221", "Agua Mineral 500ml", "Bebidas", 790.0, 0, 20),
                        new ProductoAlertaEntity("7807778889990", "Café Molido 250g", "Abarrotes", 3990.0, 11, 6)
                ));
            }

            if (movimientoRepository.count() == 0) {
                long ahora = System.currentTimeMillis();
                movimientoRepository.saveAll(List.of(
                        new MovimientoEntity(
                                "7801234567890",
                                "Entrada",
                                24,
                                "Recepción inicial de proveedor lácteo",
                                "Bodega Pudahuel (Central)",
                                ahora - 7_200_000L
                        ),
                        new MovimientoEntity(
                                "7809876543210",
                                "Salida",
                                4,
                                "Despacho a Sucursal Providencia",
                                "Bodega Pudahuel (Central)",
                                ahora - 3_600_000L
                        ),
                        new MovimientoEntity(
                                "7804443332221",
                                "Salida",
                                20,
                                "Quiebre de stock por alta demanda",
                                "Sucursal Santiago Centro",
                                ahora - 1_800_000L
                        )
                ));
            }
        };
    }
}

