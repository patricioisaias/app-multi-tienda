package com.bexai.multitienda.movimientos.dto;

import com.bexai.multitienda.movimientos.model.ProductoAlertaEntity;

public class AlertaQuiebreResponse {

    private Long id;
    private String codigoBarras;
    private String nombre;
    private String categoria;
    private Double precio;
    private Integer stock;
    private Integer stockMinimo;
    private Integer faltantes;
    private String nivelCriticidad;

    public AlertaQuiebreResponse() {
    }

    public static AlertaQuiebreResponse desdeEntidad(ProductoAlertaEntity entidad) {
        AlertaQuiebreResponse dto = new AlertaQuiebreResponse();
        dto.id = entidad.getId();
        dto.codigoBarras = entidad.getCodigoBarras();
        dto.nombre = entidad.getNombre();
        dto.categoria = entidad.getCategoria();
        dto.precio = entidad.getPrecio();
        dto.stock = entidad.getStock();
        dto.stockMinimo = entidad.getStockMinimo();
        dto.faltantes = Math.max(0, entidad.getStockMinimo() - entidad.getStock());
        dto.nivelCriticidad = entidad.getStock() <= 0 ? "AGOTADO" : "CRITICO";
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public Double getPrecio() {
        return precio;
    }

    public Integer getStock() {
        return stock;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public Integer getFaltantes() {
        return faltantes;
    }

    public String getNivelCriticidad() {
        return nivelCriticidad;
    }
}

