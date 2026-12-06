package cl.bexai.productos.controller;

import cl.bexai.productos.model.Categoria;
import cl.bexai.productos.service.CategoriaService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/categorias")
@CrossOrigin(origins = "*")
public class CategoriaController {

    private final CategoriaService service;

    public CategoriaController(CategoriaService service) {
        this.service = service;
    }

    @GetMapping
    public List<Categoria> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Categoria crear(
            @RequestBody Categoria categoria,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        return service.crear(categoria);
    }

    @PutMapping("/{id}")
    public Categoria actualizar(
            @PathVariable Long id,
            @RequestBody Categoria categoria,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        return service.actualizar(id, categoria);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @PathVariable Long id,
            @RequestParam(value = "reasignarA", required = false) String reasignarA,
            @RequestHeader(value = "X-User-Role", required = false) String rol
    ) {
        exigirAdmin(rol);
        service.eliminar(id, reasignarA);
    }

    private void exigirAdmin(String rol) {
        if (rol != null && !rol.isBlank() && !rol.toLowerCase().contains("admin")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el rol Administrador puede gestionar categorías."
            );
        }
    }
}
