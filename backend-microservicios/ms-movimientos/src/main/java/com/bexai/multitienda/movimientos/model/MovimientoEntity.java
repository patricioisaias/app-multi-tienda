package com.bexai.multitienda.movimientos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "movimientos")
public class MovimientoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String codigoBarras;

    @Column(length = 120)
    private String productoNombre = "";

    @Column(nullable = false, length = 64)
    private String tipo;

    @Column(nullable = false)
    private Integer cantidad;

    @Column
    private Integer stockAnterior;

    @Column
    private Integer stockNuevo;

    @Column
    private Integer diferencia;

    @Column(length = 255)
    private String motivo;

    @Column(nullable = false, length = 120)
    private String tienda;

    @Column(nullable = false)
    private Long fechaMillis;

    @Column(nullable = false, length = 32)
    private String estado = "ACREDITADO";

    @Column(length = 120)
    private String solicitante = "";

    @Column(length = 120)
    private String aprobadoPor = "";

    public MovimientoEntity() {
    }

    public MovimientoEntity(
            String codigoBarras,
            String tipo,
            Integer cantidad,
            String motivo,
            String tienda,
            Long fechaMillis
    ) {
        this.codigoBarras = codigoBarras;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.motivo = motivo;
        this.tienda = tienda;
        this.fechaMillis = fechaMillis;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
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

    public String getTienda() {
        return tienda;
    }

    public void setTienda(String tienda) {
        this.tienda = tienda;
    }

    public Long getFechaMillis() {
        return fechaMillis;
    }

    public void setFechaMillis(Long fechaMillis) {
        this.fechaMillis = fechaMillis;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getSolicitante() {
        return solicitante;
    }

    public void setSolicitante(String solicitante) {
        this.solicitante = solicitante;
    }

    public String getAprobadoPor() {
        return aprobadoPor;
    }

    public void setAprobadoPor(String aprobadoPor) {
        this.aprobadoPor = aprobadoPor;
    }

    public String getProductoNombre() {
        return productoNombre;
    }

    public void setProductoNombre(String productoNombre) {
        this.productoNombre = productoNombre;
    }

    public Integer getStockAnterior() {
        return stockAnterior;
    }

    public void setStockAnterior(Integer stockAnterior) {
        this.stockAnterior = stockAnterior;
    }

    public Integer getStockNuevo() {
        return stockNuevo;
    }

    public void setStockNuevo(Integer stockNuevo) {
        this.stockNuevo = stockNuevo;
    }

    public Integer getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(Integer diferencia) {
        this.diferencia = diferencia;
    }
}

