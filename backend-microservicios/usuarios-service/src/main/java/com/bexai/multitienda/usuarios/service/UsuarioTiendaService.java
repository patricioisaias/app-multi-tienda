package com.bexai.multitienda.usuarios.service;

import com.bexai.multitienda.usuarios.dto.ActualizarPerfilRequest;
import com.bexai.multitienda.usuarios.dto.ActualizarTiendaRequest;
import com.bexai.multitienda.usuarios.dto.LoginRequest;
import com.bexai.multitienda.usuarios.dto.RecuperarPasswordRequest;
import com.bexai.multitienda.usuarios.dto.RegistroUsuarioRequest;
import com.bexai.multitienda.usuarios.dto.UsuarioResponse;
import com.bexai.multitienda.usuarios.model.TiendaEntity;
import com.bexai.multitienda.usuarios.model.UsuarioEntity;
import com.bexai.multitienda.usuarios.repository.TiendaRepository;
import com.bexai.multitienda.usuarios.repository.UsuarioRepository;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioTiendaService {

    private final UsuarioRepository usuarioRepository;
    private final TiendaRepository tiendaRepository;

    public UsuarioTiendaService(UsuarioRepository usuarioRepository, TiendaRepository tiendaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.tiendaRepository = tiendaRepository;
    }

    // =========================================================================
    // OPERACIONES DE USUARIOS Y AUTENTICACION (/api/usuarios)
    // =========================================================================

    public List<UsuarioResponse> listarUsuarios() {
        return usuarioRepository.findAll()
                .stream()
                .map(UsuarioResponse::desdeEntidad)
                .toList();
    }

    public UsuarioResponse obtenerUsuarioPorId(Long id) {
        UsuarioEntity usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado con id: " + id));
        return UsuarioResponse.desdeEntidad(usuario);
    }

    public UsuarioResponse obtenerUsuarioPorEmail(String email) {
        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new NoSuchElementException("No existe un usuario con correo: " + email));
        return UsuarioResponse.desdeEntidad(usuario);
    }

    public UsuarioResponse autenticar(LoginRequest request) {
        String emailLimpio = request.getEmail().trim().toLowerCase();
        String passwordLimpia = request.getPassword().trim();

        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(emailLimpio)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no registrado"));

        if (!usuario.getPassword().equals(passwordLimpia)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Contrasena incorrecta");
        }

        return UsuarioResponse.desdeEntidad(usuario);
    }

    @Transactional
    public UsuarioResponse registrarUsuario(RegistroUsuarioRequest request) {
        String emailLimpio = request.getEmail().trim().toLowerCase();

        if (usuarioRepository.existsByEmailIgnoreCase(emailLimpio)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una cuenta registrada con el correo " + emailLimpio
            );
        }

        String rolNormalizado = normalizarRol(request.getRol());
        String puestoFinal = (request.getPuesto() != null && !request.getPuesto().isBlank())
                ? request.getPuesto().trim()
                : resolverPuestoPorRol(rolNormalizado);

        UsuarioEntity nuevo = new UsuarioEntity(
                emailLimpio,
                request.getNombre().trim(),
                puestoFinal,
                rolNormalizado,
                request.getPassword().trim()
        );

        return UsuarioResponse.desdeEntidad(usuarioRepository.save(nuevo));
    }

    @Transactional
    public UsuarioResponse recuperarPassword(RecuperarPasswordRequest request) {
        String emailLimpio = request.getEmail().trim().toLowerCase();

        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(emailLimpio)
                .orElseThrow(() -> new NoSuchElementException("No existe una cuenta registrada con el correo: " + emailLimpio));

        usuario.setPassword(request.getNuevaPassword().trim());
        return UsuarioResponse.desdeEntidad(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(Long id, ActualizarPerfilRequest request) {
        UsuarioEntity usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado con id: " + id));

        String rolNormalizado = normalizarRol(request.getRol());
        String puestoFinal = (request.getPuesto() != null && !request.getPuesto().isBlank())
                ? request.getPuesto().trim()
                : resolverPuestoPorRol(rolNormalizado);

        usuario.setNombre(request.getNombre().trim());
        usuario.setRol(rolNormalizado);
        usuario.setPuesto(puestoFinal);

        if (request.getNuevaPassword() != null && !request.getNuevaPassword().isBlank()) {
            String nuevaClave = request.getNuevaPassword().trim();
            if (nuevaClave.length() < 4) {
                throw new IllegalArgumentException("La nueva contrasena debe tener minimo 4 caracteres");
            }
            usuario.setPassword(nuevaClave);
        }

        return UsuarioResponse.desdeEntidad(usuarioRepository.save(usuario));
    }

    @Transactional
    public void eliminarUsuario(Long id) {
        if (!usuarioRepository.existsById(id)) {
            throw new NoSuchElementException("Usuario no encontrado con id: " + id);
        }
        usuarioRepository.deleteById(id);
    }

    // =========================================================================
    // OPERACIONES DE TIENDAS Y SUCURSALES (/api/tiendas)
    // =========================================================================

    public List<TiendaEntity> listarTiendas() {
        return tiendaRepository.findAllByOrderByIdAsc();
    }

    public TiendaEntity obtenerTiendaPorId(String id) {
        return tiendaRepository.findById(id.trim())
                .orElseThrow(() -> new NoSuchElementException("Sucursal no encontrada con id: " + id));
    }

    @Transactional
    public TiendaEntity crearTienda(TiendaEntity tienda) {
        if (tienda.getId() == null || tienda.getId().isBlank()) {
            throw new IllegalArgumentException("El id de la tienda es obligatorio (ej: T-05)");
        }
        if (tienda.getNombre() == null || tienda.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la tienda es obligatorio");
        }
        if (tiendaRepository.existsById(tienda.getId().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una tienda con id: " + tienda.getId());
        }
        tienda.setId(tienda.getId().trim());
        tienda.setNombre(tienda.getNombre().trim());
        tienda.setDireccion(tienda.getDireccion() != null ? tienda.getDireccion().trim() : "Sin direccion");
        tienda.setTipo(tienda.getTipo() != null && !tienda.getTipo().isBlank() ? tienda.getTipo().trim() : "Tienda Retail");
        return tiendaRepository.save(tienda);
    }

    @Transactional
    public TiendaEntity actualizarTienda(String id, ActualizarTiendaRequest request) {
        TiendaEntity tienda = tiendaRepository.findById(id.trim())
                .orElseThrow(() -> new NoSuchElementException("Sucursal no encontrada con id: " + id));

        boolean nuevoEstado = Boolean.TRUE.equals(request.getHabilitada());

        // Regla de negocio: impedir desactivar la ultima sucursal habilitada
        if (tienda.isHabilitada() && !nuevoEstado && tiendaRepository.countByHabilitadaTrue() <= 1) {
            throw new IllegalArgumentException("Debe mantener al menos una sucursal habilitada para operar.");
        }

        tienda.setHabilitada(nuevoEstado);
        if (request.getNombre() != null && !request.getNombre().isBlank()) {
            tienda.setNombre(request.getNombre().trim());
        }
        if (request.getDireccion() != null && !request.getDireccion().isBlank()) {
            tienda.setDireccion(request.getDireccion().trim());
        }
        if (request.getTipo() != null && !request.getTipo().isBlank()) {
            tienda.setTipo(request.getTipo().trim());
        }

        return tiendaRepository.save(tienda);
    }

    @Transactional
    public void eliminarTienda(String id) {
        TiendaEntity tienda = tiendaRepository.findById(id.trim())
                .orElseThrow(() -> new NoSuchElementException("Sucursal no encontrada con id: " + id));

        if (tienda.isHabilitada() && tiendaRepository.countByHabilitadaTrue() <= 1) {
            throw new IllegalArgumentException("No se puede eliminar la unica sucursal habilitada.");
        }
        tiendaRepository.delete(tienda);
    }

    // =========================================================================
    // UTILIDADES DE ROLES (Consistente con PerfilAcceso.kt en Android)
    // =========================================================================

    private String normalizarRol(String rolRaw) {
        String limpio = rolRaw == null ? "" : rolRaw.trim();
        if (limpio.toLowerCase().contains("geren")) {
            return "Gerencial";
        }
        if (limpio.toLowerCase().contains("audit")) {
            return "Auditor";
        }
        if (limpio.toLowerCase().contains("bodeg")) {
            return "Bodega";
        }
        return "Operador";
    }

    private String resolverPuestoPorRol(String rolNormalizado) {
        return switch (rolNormalizado) {
            case "Gerencial" -> "Gerencial";
            case "Auditor" -> "Auditor de Calidad";
            case "Bodega" -> "Encargado de Bodega";
            default -> "Operador de Terreno";
        };
    }
}
