package com.bexai.multitienda.usuarios.dto;

import com.bexai.multitienda.usuarios.model.UsuarioEntity;

public class UsuarioResponse {

    private Long id;
    private String email;
    private String nombre;
    private String puesto;
    private String rol;

    public UsuarioResponse() {
    }

    public UsuarioResponse(Long id, String email, String nombre, String puesto, String rol) {
        this.id = id;
        this.email = email;
        this.nombre = nombre;
        this.puesto = puesto;
        this.rol = rol;
    }

    public static UsuarioResponse desdeEntidad(UsuarioEntity entity) {
        return new UsuarioResponse(
                entity.getId(),
                entity.getEmail(),
                entity.getNombre(),
                entity.getPuesto(),
                entity.getRol()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPuesto() {
        return puesto;
    }

    public void setPuesto(String puesto) {
        this.puesto = puesto;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}
