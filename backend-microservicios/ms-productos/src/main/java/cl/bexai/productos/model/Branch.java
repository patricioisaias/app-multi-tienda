package cl.bexai.productos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA de Sucursales / Bodegas (Branch).
 */
@Entity
@Table(name = "branches")
public class Branch {

    @Id
    @Column(length = 20)
    private String id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(length = 160)
    private String direccion = "";

    @Column(length = 60)
    private String tipo = "Tienda Retail";

    @Column(nullable = false)
    private boolean habilitada = true;

    public Branch() {
    }

    public Branch(String id, String nombre, String direccion, String tipo, boolean habilitada) {
        this.id = id;
        this.nombre = nombre;
        this.direccion = direccion;
        this.tipo = tipo;
        this.habilitada = habilitada;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public boolean isHabilitada() {
        return habilitada;
    }

    public void setHabilitada(boolean habilitada) {
        this.habilitada = habilitada;
    }
}
