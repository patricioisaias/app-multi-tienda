package com.bexai.multitienda.movimientos.dto;

import jakarta.validation.constraints.NotBlank;

public class ActualizarEstadoMovimientoRequest {

    @NotBlank(message = "El estado es obligatorio (ACREDITADO o RECHAZADO)")
    private String estado;

    private Integer cantidad;

    private String motivo;

    private String aprobadoPor;

    public ActualizarEstadoMovimientoRequest() {
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getAprobadoPor() {
        return aprobadoPor;
    }

    public void setAprobadoPor(String aprobadoPor) {
        this.aprobadoPor = aprobadoPor;
    }
}
