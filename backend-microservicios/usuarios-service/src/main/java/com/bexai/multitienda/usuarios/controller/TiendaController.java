package com.bexai.multitienda.usuarios.controller;

import com.bexai.multitienda.usuarios.dto.ActualizarTiendaRequest;
import com.bexai.multitienda.usuarios.model.TiendaEntity;
import com.bexai.multitienda.usuarios.service.UsuarioTiendaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tiendas")
@CrossOrigin(origins = "*")
public class TiendaController {

    private final UsuarioTiendaService service;

    public TiendaController(UsuarioTiendaService service) {
        this.service = service;
    }

    /**
     * GET /api/tiendas - Lista todas las sucursales y bodegas con su estado de habilitacion.
     */
    @GetMapping
    public ResponseEntity<List<TiendaEntity>> listarTiendas() {
        return ResponseEntity.ok(service.listarTiendas());
    }

    /**
     * GET /api/tiendas/{id} - Obtiene una sucursal por ID (ej: T-01).
     */
    @GetMapping("/{id}")
    public ResponseEntity<TiendaEntity> obtenerPorId(@PathVariable("id") String id) {
        return ResponseEntity.ok(service.obtenerTiendaPorId(id));
    }

    /**
     * POST /api/tiendas - Crea una nueva sucursal.
     */
    @PostMapping
    public ResponseEntity<TiendaEntity> crearTienda(@RequestBody TiendaEntity tienda) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearTienda(tienda));
    }

    /**
     * PUT /api/tiendas/{id} - Activa o desactiva una tienda (y actualiza sus datos opcionales).
     */
    @PutMapping("/{id}")
    public ResponseEntity<TiendaEntity> actualizarTienda(
            @PathVariable("id") String id,
            @Valid @RequestBody ActualizarTiendaRequest request
    ) {
        return ResponseEntity.ok(service.actualizarTienda(id, request));
    }

    /**
     * DELETE /api/tiendas/{id} - Elimina una tienda por su ID.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarTienda(@PathVariable("id") String id) {
        service.eliminarTienda(id);
        return ResponseEntity.noContent().build();
    }
}
