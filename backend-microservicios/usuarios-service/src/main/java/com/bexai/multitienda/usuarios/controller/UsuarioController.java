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

    /**
     * GET /api/usuarios - Lista todos los usuarios registrados.
     */
    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarUsuarios() {
        return ResponseEntity.ok(service.listarUsuarios());
    }

    /**
     * GET /api/usuarios/{id} - Obtiene un usuario por su identificador.
     */
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtenerPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(service.obtenerUsuarioPorId(id));
    }

    /**
     * GET /api/usuarios/email/{email} - Busca un usuario por correo electronico.
     */
    @GetMapping("/email/{email}")
    public ResponseEntity<UsuarioResponse> obtenerPorEmail(@PathVariable("email") String email) {
        return ResponseEntity.ok(service.obtenerUsuarioPorEmail(email));
    }

    /**
     * POST /api/usuarios/login - Autentica credenciales de usuario.
     */
    @PostMapping("/login")
    public ResponseEntity<UsuarioResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(service.autenticar(request));
    }

    /**
     * POST /api/usuarios/registro - Registra un nuevo usuario en uno de los 4 roles.
     */
    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroUsuarioRequest request) {
        UsuarioResponse creado = service.registrarUsuario(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * PUT /api/usuarios/recuperar - Restablece la contrasena de un correo registrado.
     */
    @PutMapping("/recuperar")
    public ResponseEntity<UsuarioResponse> recuperarPassword(@Valid @RequestBody RecuperarPasswordRequest request) {
        return ResponseEntity.ok(service.recuperarPassword(request));
    }

    /**
     * PUT /api/usuarios/{id} - Modifica los datos de perfil de un usuario.
     */
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizarPerfil(
            @PathVariable("id") Long id,
            @Valid @RequestBody ActualizarPerfilRequest request
    ) {
        return ResponseEntity.ok(service.actualizarPerfil(id, request));
    }

    /**
     * DELETE /api/usuarios/{id} - Elimina un usuario por su ID.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUsuario(@PathVariable("id") Long id) {
        service.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }
}
