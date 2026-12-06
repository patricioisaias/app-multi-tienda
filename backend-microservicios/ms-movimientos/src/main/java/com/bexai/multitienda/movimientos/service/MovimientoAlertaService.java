package com.bexai.multitienda.movimientos.service;

import com.bexai.multitienda.movimientos.dto.ActualizarEstadoMovimientoRequest;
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

        String estadoFinal = (request.getEstado() != null && !request.getEstado().isBlank())
                ? request.getEstado().trim().toUpperCase(Locale.ROOT)
                : "ACREDITADO";
        String solicitanteLimpio = request.getSolicitante() != null ? request.getSolicitante().trim() : "";
        String aprobadoPorLimpio = request.getAprobadoPor() != null ? request.getAprobadoPor().trim() : "";

        // Solo aplicar cambio de stock si el movimiento ingresa directamente como ACREDITADO
        if ("ACREDITADO".equals(estadoFinal)) {
            aplicarCambioStock(codigoLimpio, tipoLimpio, request.getCantidad());
        }

        MovimientoEntity movimiento = new MovimientoEntity(
                codigoLimpio,
                tipoLimpio,
                request.getCantidad(),
                motivoLimpio,
                tiendaLimpia,
                fecha
        );
        movimiento.setEstado(estadoFinal);
        movimiento.setSolicitante(solicitanteLimpio);
        movimiento.setAprobadoPor(aprobadoPorLimpio);
        if (request.getProductoNombre() != null) {
            movimiento.setProductoNombre(request.getProductoNombre().trim());
        }
        movimiento.setStockAnterior(request.getStockAnterior());
        movimiento.setStockNuevo(request.getStockNuevo());
        movimiento.setDiferencia(request.getDiferencia());

        return movimientoRepository.save(movimiento);
    }

    @Transactional
    public MovimientoEntity actualizarEstadoMovimiento(Long id, ActualizarEstadoMovimientoRequest request) {
        MovimientoEntity movimiento = movimientoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe un movimiento con id: " + id));

        String nuevoEstado = request.getEstado().trim().toUpperCase(Locale.ROOT);
        if (!"ACREDITADO".equals(nuevoEstado) && !"RECHAZADO".equals(nuevoEstado)) {
            throw new IllegalArgumentException("Estado invalido: " + nuevoEstado);
        }

        int cantidadFinal = request.getCantidad() != null && request.getCantidad() > 0
                ? request.getCantidad()
                : movimiento.getCantidad();

        if ("PENDIENTE".equalsIgnoreCase(movimiento.getEstado()) && "ACREDITADO".equals(nuevoEstado)) {
            aplicarCambioStock(movimiento.getCodigoBarras(), movimiento.getTipo(), cantidadFinal);
        }

        movimiento.setEstado(nuevoEstado);
        movimiento.setCantidad(cantidadFinal);
        if (request.getMotivo() != null && !request.getMotivo().isBlank()) {
            movimiento.setMotivo(request.getMotivo().trim());
        }
        if (request.getAprobadoPor() != null && !request.getAprobadoPor().isBlank()) {
            movimiento.setAprobadoPor(request.getAprobadoPor().trim());
        }
        return movimientoRepository.save(movimiento);
    }

    private void aplicarCambioStock(String codigoBarras, String tipo, int cantidad) {
        productoAlertaRepository.findByCodigoBarras(codigoBarras).ifPresent(producto -> {
            String tipoNorm = tipo.toLowerCase(Locale.ROOT);
            int nuevoStock = producto.getStock();

            if (tipoNorm.contains("salida") || tipoNorm.contains("merma")) {
                if (cantidad > producto.getStock()) {
                    throw new IllegalArgumentException(
                            "Stock insuficiente para " + producto.getNombre()
                                    + " (disponible: " + producto.getStock() + ")"
                    );
                }
                nuevoStock = producto.getStock() - cantidad;
            } else if (tipoNorm.contains("conteo")) {
                nuevoStock = cantidad;
            } else {
                nuevoStock = producto.getStock() + cantidad;
            }

            producto.setStock(nuevoStock);
            productoAlertaRepository.save(producto);
        });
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
