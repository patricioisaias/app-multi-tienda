package com.bexai.multitienda.usuarios.dto;

import jakarta.validation.constraints.NotNull;

public class ActualizarTiendaRequest {

    private String nombre;
    private String direccion;
    private String tipo;

    @NotNull(message = "El estado habilitada es obligatorio")
    private Boolean habilitada;

    public ActualizarTiendaRequest() {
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

    public Boolean getHabilitada() {
        return habilitada;
    }

    public void setHabilitada(Boolean habilitada) {
        this.habilitada = habilitada;
    }
}
