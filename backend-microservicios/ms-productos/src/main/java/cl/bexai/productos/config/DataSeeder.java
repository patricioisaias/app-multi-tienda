package cl.bexai.productos.config;

import cl.bexai.productos.model.Categoria;
import cl.bexai.productos.model.Producto;
import cl.bexai.productos.repository.CategoriaRepository;
import cl.bexai.productos.repository.ProductoRepository;
import cl.bexai.productos.service.BranchInventoryService;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;

/**
 * Semilla controlada de categorías y 21 productos de prueba distribuidos en 4 sucursales.
 * Idempotente (no duplica registros) y desactivada automáticamente en perfil 'prod'.
 */
@Configuration
@Profile("!prod")
public class DataSeeder {

    private static final String PUDAHUEL = "Bodega Pudahuel (Central)";
    private static final String SANTIAGO = "Sucursal Santiago Centro";
    private static final String PROVIDENCIA = "Tienda Providencia";
    private static final String SUR = "Bodega Logística Sur";

    @Bean
    @Order(1)
    CommandLineRunner sembrarProductosYCategorias(
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            BranchInventoryService branchInventoryService
    ) {
        return args -> {
            List<Categoria> categoriasBase = List.of(
                    new Categoria("Lácteos", "Leches, yogures, quesos y derivados"),
                    new Categoria("Abarrotes", "Arroz, pastas, aceites, legumbres y básicos"),
                    new Categoria("Bebidas", "Aguas, jugos, gaseosas e isotónicas"),
                    new Categoria("Limpieza", "Detergentes, cloro y aseo del hogar"),
                    new Categoria("Panadería", "Pan de molde, hallullas y repostería"),
                    new Categoria("Snacks", "Galletas, frutos secos y colaciones"),
                    new Categoria("Higiene", "Cuidado personal y artículos de baño"),
                    new Categoria("Congelados", "Verduras, carnes y preparados congelados")
            );

            for (Categoria cat : categoriasBase) {
                if (!categoriaRepository.existsByNombreIgnoreCase(cat.getNombre())) {
                    categoriaRepository.save(cat);
                }
            }

            List<Producto> catalogoInicial = List.of(
                    // 6 productos base
                    new Producto("7801234567890", "Leche Entera 1L", "Lácteos", 1290.0, 24, 10, PUDAHUEL),
                    new Producto("7809876543210", "Arroz Grado 1 1kg", "Abarrotes", 1590.0, 8, 12, SANTIAGO),
                    new Producto("7801112223334", "Aceite Vegetal 900ml", "Abarrotes", 2490.0, 3, 6, PROVIDENCIA),
                    new Producto("7805556667778", "Detergente 3kg", "Limpieza", 7990.0, 15, 5, SUR),
                    new Producto("7804443332221", "Agua Mineral 500ml", "Bebidas", 790.0, 0, 20, SANTIAGO),
                    new Producto("7807778889990", "Café Molido 250g", "Abarrotes", 3990.0, 11, 6, PROVIDENCIA),
                    // 15 productos adicionales (stock suficiente, bajo mínimo, sin stock y stock elevado)
                    new Producto("7802001000011", "Yogurt Natural 150g", "Lácteos", 590.0, 42, 15, PUDAHUEL),
                    new Producto("7802001000028", "Queso Gauda Laminado 250g", "Lácteos", 3290.0, 4, 10, PROVIDENCIA),
                    new Producto("7802001000035", "Fideos Espagueti 400g", "Abarrotes", 1190.0, 85, 20, PUDAHUEL),
                    new Producto("7802001000042", "Azúcar Granulada 1kg", "Abarrotes", 1450.0, 28, 12, SUR),
                    new Producto("7802001000059", "Bebida Cola 1.5L", "Bebidas", 1890.0, 70, 15, PUDAHUEL),
                    new Producto("7802001000066", "Jugo Naranja Natural 1L", "Bebidas", 1690.0, 5, 12, SANTIAGO),
                    new Producto("7802001000073", "Cloro Gel 1L", "Limpieza", 2190.0, 0, 8, SUR),
                    new Producto("7802001000080", "Lavalozas Limón 750ml", "Limpieza", 1990.0, 22, 8, SANTIAGO),
                    new Producto("7802001000097", "Pan Molde Integral 600g", "Panadería", 2390.0, 0, 10, PROVIDENCIA),
                    new Producto("7802001000103", "Pan Blanco Familiar 550g", "Panadería", 2090.0, 6, 10, SANTIAGO),
                    new Producto("7802001000110", "Galletas de Avena 200g", "Snacks", 1390.0, 34, 10, PROVIDENCIA),
                    new Producto("7802001000127", "Mix Frutos Secos 150g", "Snacks", 2890.0, 2, 8, PROVIDENCIA),
                    new Producto("7802001000134", "Jabón Líquido 500ml", "Higiene", 2690.0, 65, 12, SUR),
                    new Producto("7802001000141", "Shampoo Hidratante 400ml", "Higiene", 4290.0, 4, 8, SANTIAGO),
                    new Producto("7802001000158", "Choclo Desgranado 500g", "Congelados", 1850.0, 18, 8, SUR)
            );

            for (Producto prod : catalogoInicial) {
                if (!productoRepository.existsByCodigoBarras(prod.getCodigoBarras())) {
                    productoRepository.save(prod);
                }
            }

            // Reconciliar existencias iniciales en su sucursal original
            branchInventoryService.asegurarSucursalesYReconciliar();

            // Demostración controlada multisucursal (mismos productos con stock distinto por sucursal)
            productoRepository.findByCodigoBarras("7801234567890").ifPresent(p -> {
                if (branchInventoryService.listarPorProducto(p.getId()).size() == 1) {
                    branchInventoryService.actualizarStockEnSucursal(BranchInventoryService.ID_SANTIAGO, p.getId(), 14, 10);
                    branchInventoryService.actualizarStockEnSucursal(BranchInventoryService.ID_PROVIDENCIA, p.getId(), 6, 8);
                }
            });
            productoRepository.findByCodigoBarras("7809876543210").ifPresent(p -> {
                if (branchInventoryService.listarPorProducto(p.getId()).size() == 1) {
                    branchInventoryService.actualizarStockEnSucursal(BranchInventoryService.ID_PUDAHUEL, p.getId(), 30, 10);
                }
            });
        };
    }
}
