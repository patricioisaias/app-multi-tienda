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
        return usuarioRepository.findByActivoTrueOrderByNombreAsc()
                .stream()
                .map(UsuarioResponse::desdeEntidad)
                .toList();
    }

    public UsuarioResponse obtenerUsuarioPorId(Long id) {
        UsuarioEntity usuario = usuarioRepository.findById(id)
                .filter(UsuarioEntity::isActivo)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado con id: " + id));
        return UsuarioResponse.desdeEntidad(usuario);
    }

    public UsuarioResponse obtenerUsuarioPorEmail(String email) {
        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(email.trim())
                .filter(UsuarioEntity::isActivo)
                .orElseThrow(() -> new NoSuchElementException("No existe un usuario activo con correo: " + email));
        return UsuarioResponse.desdeEntidad(usuario);
    }

    public UsuarioResponse autenticar(LoginRequest request) {
        String emailLimpio = request.getEmail().trim().toLowerCase();
        String passwordLimpia = request.getPassword().trim();

        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(emailLimpio)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no registrado"));

        if (!usuario.isActivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Esta cuenta fue desactivada por un Administrador");
        }

        if (!usuario.getPassword().equals(passwordLimpia)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Contrasena incorrecta");
        }

        return UsuarioResponse.desdeEntidad(usuario);
    }

    @Transactional
    public UsuarioResponse registrarUsuario(RegistroUsuarioRequest request, String rolSolicitante) {
        exigirAdminSiHeaderPresente(rolSolicitante, "Solo un Administrador puede registrar nuevos usuarios.");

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
        nuevo.setActivo(true);

        return UsuarioResponse.desdeEntidad(usuarioRepository.save(nuevo));
    }

    @Transactional
    public UsuarioResponse recuperarPassword(RecuperarPasswordRequest request) {
        String emailLimpio = request.getEmail().trim().toLowerCase();

        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(emailLimpio)
                .filter(UsuarioEntity::isActivo)
                .orElseThrow(() -> new NoSuchElementException("No existe una cuenta activa registrada con el correo: " + emailLimpio));

        usuario.setPassword(request.getNuevaPassword().trim());
        return UsuarioResponse.desdeEntidad(usuarioRepository.save(usuario));
    }

    /**
     * Edicion del perfil personal: solo permite actualizar nombre y contrasena.
     * Ignora cualquier intento de modificar el rol o puesto.
     */
    @Transactional
    public UsuarioResponse actualizarMiPerfil(Long id, ActualizarPerfilRequest request) {
        UsuarioEntity usuario = usuarioRepository.findById(id)
                .filter(UsuarioEntity::isActivo)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado con id: " + id));

        usuario.setNombre(request.getNombre().trim());
        aplicarPasswordOpcional(usuario, request.getNuevaPassword());
        return UsuarioResponse.desdeEntidad(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(
            Long id,
            ActualizarPerfilRequest request,
            String rolSolicitante,
            String emailSolicitante
    ) {
        UsuarioEntity usuario = usuarioRepository.findById(id)
                .filter(UsuarioEntity::isActivo)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado con id: " + id));

        String rolSolicitado = normalizarRol(request.getRol());
        boolean intentaCambiarRol = !rolSolicitado.equalsIgnoreCase(usuario.getRol());

        // Proteccion 1: solo un Administrador puede cambiar roles
        if (intentaCambiarRol) {
            exigirAdminSiHeaderPresente(rolSolicitante, "No tienes permisos para cambiar roles de usuario.");
        }

        // Proteccion 2: nadie (ni siquiera un Admin) puede modificar su propio rol
        boolean esCuentaPropia = emailSolicitante != null
                && !emailSolicitante.isBlank()
                && usuario.getEmail().equalsIgnoreCase(emailSolicitante.trim());
        if (esCuentaPropia && intentaCambiarRol) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes modificar tu propio rol desde la aplicacion."
            );
        }

        // Proteccion 3: impedir dejar el sistema sin administradores activos
        if (intentaCambiarRol
                && "Admin".equalsIgnoreCase(usuario.getRol())
                && usuarioRepository.countByActivoTrueAndRolIgnoreCase("Admin") <= 1) {
            throw new IllegalArgumentException("Debe mantenerse al menos un Administrador activo en el sistema.");
        }

        String rolFinal = intentaCambiarRol ? rolSolicitado : usuario.getRol();
        String puestoFinal = intentaCambiarRol
                ? resolverPuestoPorRol(rolFinal)
                : usuario.getPuesto();

        usuario.setNombre(request.getNombre().trim());
        usuario.setRol(rolFinal);
        usuario.setPuesto(puestoFinal);
        aplicarPasswordOpcional(usuario, request.getNuevaPassword());

        return UsuarioResponse.desdeEntidad(usuarioRepository.save(usuario));
    }

    /**
     * Desactivacion logica (soft delete): marca activo = false para preservar historial y auditoria.
     */
    @Transactional
    public void eliminarUsuario(Long id, String rolSolicitante, String emailSolicitante) {
        exigirAdminSiHeaderPresente(rolSolicitante, "Solo un Administrador puede desactivar usuarios.");

        UsuarioEntity usuario = usuarioRepository.findById(id)
                .filter(UsuarioEntity::isActivo)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado con id: " + id));

        if (emailSolicitante != null && !emailSolicitante.isBlank()
                && usuario.getEmail().equalsIgnoreCase(emailSolicitante.trim())) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta.");
        }

        if ("Admin".equalsIgnoreCase(usuario.getRol())
                && usuarioRepository.countByActivoTrueAndRolIgnoreCase("Admin") <= 1) {
            throw new IllegalArgumentException("No se puede desactivar el unico Administrador activo.");
        }

        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }

    private void aplicarPasswordOpcional(UsuarioEntity usuario, String nuevaPassword) {
        if (nuevaPassword != null && !nuevaPassword.isBlank()) {
            String nuevaClave = nuevaPassword.trim();
            if (nuevaClave.length() < 4) {
                throw new IllegalArgumentException("La nueva contrasena debe tener minimo 4 caracteres");
            }
            usuario.setPassword(nuevaClave);
        }
    }

    private void exigirAdminSiHeaderPresente(String rolSolicitante, String mensaje) {
        if (rolSolicitante != null && !rolSolicitante.isBlank()
                && !rolSolicitante.trim().toLowerCase().contains("admin")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, mensaje);
        }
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
    // UTILIDADES DE ROLES
    // =========================================================================

    private String normalizarRol(String rolRaw) {
        String limpio = rolRaw == null ? "" : rolRaw.trim();
        if (limpio.toLowerCase().contains("geren")) {
            return "Gerencial";
        }
        if (limpio.toLowerCase().contains("admin")) {
            return "Admin";
        }
        if (limpio.toLowerCase().contains("bodeg")) {
            return "Bodega";
        }
        return "Operador";
    }

    private String resolverPuestoPorRol(String rolNormalizado) {
        return switch (rolNormalizado) {
            case "Gerencial" -> "Gerencial";
            case "Admin" -> "Administrador";
            case "Bodega" -> "Encargado de Bodega";
            default -> "Operador de Terreno";
        };
    }
}
