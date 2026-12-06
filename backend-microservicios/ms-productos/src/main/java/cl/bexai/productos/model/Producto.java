package cl.bexai.productos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA del catálogo de productos (Microservicio 2).
 */
@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_barras", nullable = false, unique = true, length = 20)
    private String codigoBarras;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 80)
    private String marca = "";

    @Column(nullable = false, length = 60)
    private String categoria;

    @Column(nullable = false)
    private Double precio;

    @Column(nullable = false)
    private Integer stock;

    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo;

    @Column(nullable = false, length = 80)
    private String sucursal = "Bodega Pudahuel (Central)";

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    public Producto() {
    }

    public Producto(String codigoBarras, String nombre, String categoria,
                    Double precio, Integer stock, Integer stockMinimo) {
        this(codigoBarras, nombre, categoria, precio, stock, stockMinimo, "Bodega Pudahuel (Central)");
    }

    public Producto(String codigoBarras, String nombre, String categoria,
                    Double precio, Integer stock, Integer stockMinimo, String sucursal) {
        this.codigoBarras = codigoBarras;
        this.nombre = nombre;
        this.categoria = categoria;
        this.precio = precio;
        this.stock = stock;
        this.stockMinimo = stockMinimo;
        this.sucursal = (sucursal == null || sucursal.isBlank()) ? "Bodega Pudahuel (Central)" : sucursal;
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

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca == null ? "" : marca.trim();
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public Double getPrecio() {
        return precio;
    }

    public void setPrecio(Double precio) {
        this.precio = precio;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public String getSucursal() {
        return sucursal;
    }

    public void setSucursal(String sucursal) {
        this.sucursal = (sucursal == null || sucursal.isBlank()) ? "Bodega Pudahuel (Central)" : sucursal;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = (imagenUrl == null || imagenUrl.isBlank()) ? null : imagenUrl.trim();
    }
}
