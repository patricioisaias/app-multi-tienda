package cl.bexai.productos.config;

import cl.bexai.productos.service.BranchInventoryService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

/**
 * Reconciliación segura que se ejecuta en todos los perfiles (incluido 'prod'):
 * asegura las sucursales oficiales y crea un único registro en `branch_inventory`
 * para cualquier producto heredado sin inventario asignado, sin inventar existencias
 * en las demás sucursales.
 */
@Configuration
public class BranchInventoryMigrationConfig {

    @Bean
    @Order(2)
    CommandLineRunner reconciliarInventarioPorSucursal(BranchInventoryService branchInventoryService) {
        return args -> branchInventoryService.asegurarSucursalesYReconciliar();
    }
}
