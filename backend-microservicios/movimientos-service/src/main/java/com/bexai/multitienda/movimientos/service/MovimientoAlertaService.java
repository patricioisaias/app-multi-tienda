package com.bexai.multitienda.movimientos.service;

import com.bexai.multitienda.movimientos.dto.AlertaQuiebreResponse;
import com.bexai.multitienda.movimientos.dto.MovimientoRequest;
import com.bexai.multitienda.movimientos.model.MovimientoEntity;
import com.bexai.multitienda.movimientos.model.ProductoAlertaEntity;
import com.bexai.multitienda.movimientos.repository.MovimientoRepository;
import com.bexai.multitienda.movimientos.repository.ProductoAlertaRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovimientoAlertaService {

    private final MovimientoRepository movimientoRepository;
    private final ProductoAlertaRepository productoAlertaRepository;

    public MovimientoAlertaService(
            MovimientoRepository movimientoRepository,
            ProductoAlertaRepository productoAlertaRepository
    ) {
        this.movimientoRepository = movimientoRepository;
        this.productoAlertaRepository = productoAlertaRepository;
    }

    public List<MovimientoEntity> listarTodosLosMovimientos() {
        return movimientoRepository.findAllByOrderByFechaMillisDesc();
    }

    public List<MovimientoEntity> listarMovimientosPorCodigo(String codigoBarras) {
        return movimientoRepository.findByCodigoBarrasOrderByFechaMillisDesc(codigoBarras.trim());
    }

    @Transactional
    public MovimientoEntity registrarMovimiento(MovimientoRequest request) {
        String codigoLimpio = request.getCodigoBarras().trim();
        String tipoLimpio = request.getTipo().trim();
        String motivoLimpio = request.getMotivo() != null ? request.getMotivo().trim() : "";
        String tiendaLimpia = (request.getTienda() != null && !request.getTienda().isBlank())
                ? request.getTienda().trim()
                : "Bodega Pudahuel (Central)";
        long fecha = request.getFechaMillis() != null && request.getFechaMillis() > 0
                ? request.getFechaMillis()
                : System.currentTimeMillis();

        // Actualizar stock del producto si existe en la tabla de stock para alertas en tiempo real
        productoAlertaRepository.findByCodigoBarras(codigoLimpio).ifPresent(producto -> {
            String tipoNorm = tipoLimpio.toLowerCase(Locale.ROOT);
            int nuevoStock = producto.getStock();

            if (tipoNorm.contains("salida") || tipoNorm.contains("merma")) {
                if (request.getCantidad() > producto.getStock()) {
                    throw new IllegalArgumentException(
                            "Stock insuficiente para " + producto.getNombre()
                                    + " (disponible: " + producto.getStock() + ")"
                    );
                }
                nuevoStock = producto.getStock() - request.getCantidad();
            } else if (tipoNorm.contains("conteo")) {
                nuevoStock = request.getCantidad();
            } else {
                // Entrada o Reposicion
                nuevoStock = producto.getStock() + request.getCantidad();
            }

            producto.setStock(nuevoStock);
            productoAlertaRepository.save(producto);
        });

        MovimientoEntity movimiento = new MovimientoEntity(
                codigoLimpio,
                tipoLimpio,
                request.getCantidad(),
                motivoLimpio,
                tiendaLimpia,
                fecha
        );

        return movimientoRepository.save(movimiento);
    }

    @Transactional
    public void eliminarMovimiento(Long id) {
        if (!movimientoRepository.existsById(id)) {
            throw new IllegalArgumentException("No existe un movimiento con id: " + id);
        }
        movimientoRepository.deleteById(id);
    }

    public List<AlertaQuiebreResponse> listarAlertasDeQuiebre() {
        return productoAlertaRepository.findProductosEnQuiebre()
                .stream()
                .map(AlertaQuiebreResponse::desdeEntidad)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerResumenAlertas() {
        List<ProductoAlertaEntity> todos = productoAlertaRepository.findAll();
        long totalQuiebres = todos.stream()
                .filter(p -> p.getStock() <= p.getStockMinimo())
                .count();
        int totalSkus = todos.size();
        int totalUnidades = todos.stream().mapToInt(ProductoAlertaEntity::getStock).sum();
        double porcentajeQuiebre = totalSkus > 0 ? (totalQuiebres * 100.0) / totalSkus : 0.0;

        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("totalSkus", totalSkus);
        resumen.put("totalUnidades", totalUnidades);
        resumen.put("totalQuiebres", totalQuiebres);
        resumen.put("porcentajeQuiebre", Math.round(porcentajeQuiebre * 10.0) / 10.0);
        resumen.put("totalMovimientos", movimientoRepository.count());
        return resumen;
    }
}
