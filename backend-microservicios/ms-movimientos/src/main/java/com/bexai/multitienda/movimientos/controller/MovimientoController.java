package com.bexai.multitienda.movimientos.controller;

import com.bexai.multitienda.movimientos.dto.ActualizarEstadoMovimientoRequest;
import com.bexai.multitienda.movimientos.dto.MovimientoRequest;
import com.bexai.multitienda.movimientos.model.MovimientoEntity;
import com.bexai.multitienda.movimientos.service.MovimientoAlertaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movimientos")
@CrossOrigin(origins = "*")
public class MovimientoController {

    private final MovimientoAlertaService service;

    public MovimientoController(MovimientoAlertaService service) {
        this.service = service;
    }

    /**
     * GET /api/movimientos - Historial completo de auditoria ordenado del mas reciente al mas antiguo.
     */
    @GetMapping
    public ResponseEntity<List<MovimientoEntity>> listarMovimientos() {
        return ResponseEntity.ok(service.listarTodosLosMovimientos());
    }

    /**
     * GET /api/movimientos/codigo/{ean} - Movimientos filtrados por codigo de barras EAN.
     */
    @GetMapping("/codigo/{ean}")
    public ResponseEntity<List<MovimientoEntity>> listarPorCodigo(@PathVariable("ean") String ean) {
        return ResponseEntity.ok(service.listarMovimientosPorCodigo(ean));
    }

    /**
     * POST /api/movimientos - Registrar entrada, salida, conteo o reposicion.
     */
    @PostMapping
    public ResponseEntity<MovimientoEntity> registrarMovimiento(@Valid @RequestBody MovimientoRequest request) {
        MovimientoEntity creado = service.registrarMovimiento(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * PATCH /api/movimientos/{id}/estado - Acreditar (con posible modificación) o rechazar una solicitud pendiente.
     */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<MovimientoEntity> actualizarEstado(
            @PathVariable("id") Long id,
            @Valid @RequestBody ActualizarEstadoMovimientoRequest request
    ) {
        MovimientoEntity actualizado = service.actualizarEstadoMovimiento(id, request);
        return ResponseEntity.ok(actualizado);
    }

    /**
     * DELETE /api/movimientos/{id} - Eliminar movimiento por ID (soporte administrativo/pruebas).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMovimiento(@PathVariable("id") Long id) {
        service.eliminarMovimiento(id);
        return ResponseEntity.noContent().build();
    }
}

