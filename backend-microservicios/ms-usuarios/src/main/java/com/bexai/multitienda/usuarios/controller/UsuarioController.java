package com.bexai.multitienda.usuarios.controller;

import com.bexai.multitienda.usuarios.dto.ActualizarPerfilRequest;
import com.bexai.multitienda.usuarios.dto.LoginRequest;
import com.bexai.multitienda.usuarios.dto.RecuperarPasswordRequest;
import com.bexai.multitienda.usuarios.dto.RegistroUsuarioRequest;
import com.bexai.multitienda.usuarios.dto.UsuarioResponse;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioController {

    private final UsuarioTiendaService service;

    public UsuarioController(UsuarioTiendaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarUsuarios() {
        return ResponseEntity.ok(service.listarUsuarios());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtenerPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(service.obtenerUsuarioPorId(id));
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<UsuarioResponse> obtenerPorEmail(@PathVariable("email") String email) {
        return ResponseEntity.ok(service.obtenerUsuarioPorEmail(email));
    }

    @PostMapping("/login")
    public ResponseEntity<UsuarioResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(service.autenticar(request));
    }

    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registrar(
            @Valid @RequestBody RegistroUsuarioRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String rolSolicitante
    ) {
        UsuarioResponse creado = service.registrarUsuario(request, rolSolicitante);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/recuperar")
    public ResponseEntity<UsuarioResponse> recuperarPassword(@Valid @RequestBody RecuperarPasswordRequest request) {
        return ResponseEntity.ok(service.recuperarPassword(request));
    }

    /**
     * PUT /api/usuarios/mi-perfil/{id} - Edicion segura del perfil propio:
     * actualiza nombre y contrasena opcional; NUNCA permite cambiar el rol.
     */
    @PutMapping("/mi-perfil/{id}")
    public ResponseEntity<UsuarioResponse> actualizarMiPerfil(
            @PathVariable("id") Long id,
            @Valid @RequestBody ActualizarPerfilRequest request
    ) {
        return ResponseEntity.ok(service.actualizarMiPerfil(id, request));
    }

    /**
     * PUT /api/usuarios/{id} - Edicion administrativa de usuario.
     * Protege contra cambio de rol por usuarios no-Admin y contra auto-modificacion del rol propio.
     */
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizarPerfil(
            @PathVariable("id") Long id,
            @Valid @RequestBody ActualizarPerfilRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String rolSolicitante,
            @RequestHeader(value = "X-User-Email", required = false) String emailSolicitante
    ) {
        return ResponseEntity.ok(service.actualizarPerfil(id, request, rolSolicitante, emailSolicitante));
    }

    /**
     * DELETE /api/usuarios/{id} - Desactivacion logica (soft delete) de un usuario.
     * Preserva historial de movimientos y auditorias.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUsuario(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-User-Role", required = false) String rolSolicitante,
            @RequestHeader(value = "X-User-Email", required = false) String emailSolicitante
    ) {
        service.eliminarUsuario(id, rolSolicitante, emailSolicitante);
        return ResponseEntity.noContent().build();
    }
}
