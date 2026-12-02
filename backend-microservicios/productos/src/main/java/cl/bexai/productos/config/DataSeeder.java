package cl.bexai.productos.config;

import cl.bexai.productos.model.Producto;
import cl.bexai.productos.repository.ProductoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Carga los mismos 6 productos de ejemplo que la app Android la primera vez
 * que se levanta el microservicio (si la tabla está vacía).
 */
@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner sembrarProductos(ProductoRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.saveAll(List.of(
                    new Producto("7801234567890", "Leche Entera 1L", "Lácteos", 1290.0, 24, 10),
                    new Producto("7809876543210", "Arroz Grado 1 1kg", "Abarrotes", 1590.0, 8, 12),
                    new Producto("7801112223334", "Aceite Vegetal 900ml", "Abarrotes", 2490.0, 3, 6),
                    new Producto("7805556667778", "Detergente 3kg", "Limpieza", 7990.0, 15, 5),
                    new Producto("7804443332221", "Agua Mineral 500ml", "Bebidas", 790.0, 0, 20),
                    new Producto("7807778889990", "Café Molido 250g", "Abarrotes", 3990.0, 11, 6)
            ));
        };
    }
}
