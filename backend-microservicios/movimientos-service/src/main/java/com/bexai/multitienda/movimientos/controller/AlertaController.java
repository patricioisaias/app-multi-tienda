package com.bexai.multitienda.movimientos.controller;

import com.bexai.multitienda.movimientos.dto.AlertaQuiebreResponse;
import com.bexai.multitienda.movimientos.service.MovimientoAlertaService;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alertas")
@CrossOrigin(origins = "*")
public class AlertaController {

    private final MovimientoAlertaService service;

    public AlertaController(MovimientoAlertaService service) {
        this.service = service;
    }

    /**
     * GET /api/alertas/quiebres - Lista todos los productos cuyo stock <= stockMinimo.
     */
    @GetMapping("/quiebres")
    public ResponseEntity<List<AlertaQuiebreResponse>> listarQuiebres() {
        return ResponseEntity.ok(service.listarAlertasDeQuiebre());
    }

    /**
     * GET /api/alertas/resumen - KPIs consolidados para el Dashboard Gerencial.
     */
    @GetMapping("/resumen")
    public ResponseEntity<Map<String, Object>> obtenerResumen() {
        return ResponseEntity.ok(service.obtenerResumenAlertas());
    }
}

