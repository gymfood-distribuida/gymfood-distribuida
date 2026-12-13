package com.gymfood.catalogo.infrastructure.out.persistence.dynamodb;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;

import java.math.BigDecimal;

/**
 * Entidad de persistencia DynamoDB para la tabla de catálogo con GSI categoria-index.
 */
@DynamoDbBean
public class ProductoDynamoEntity {

    private String productoId;
    private String nombre;
    private String nombreNormalizado;
    private String descripcion;
    private String categoria;
    private String tablaNutricionalJson;
    private BigDecimal precioVenta;
    private BigDecimal costoAdquisicion;
    private BigDecimal margenBruto;
    private BigDecimal margenPorcentaje;
    private String estado;
    private String imagenKey;
    private String creadoEn;
    private String actualizadoEn;

    public ProductoDynamoEntity() {
    }

    @DynamoDbPartitionKey
    @DynamoDbAttribute("producto_id")
    public String getProductoId() {
        return productoId;
    }

    public void setProductoId(String productoId) {
        this.productoId = productoId;
    }

    @DynamoDbAttribute("nombre")
    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    @DynamoDbAttribute("nombre_normalizado")
    public String getNombreNormalizado() {
        return nombreNormalizado;
    }

    public void setNombreNormalizado(String nombreNormalizado) {
        this.nombreNormalizado = nombreNormalizado;
    }

    @DynamoDbAttribute("descripcion")
    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    @DynamoDbSecondaryPartitionKey(indexNames = "categoria-index")
    @DynamoDbAttribute("categoria")
    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    @DynamoDbAttribute("tabla_nutricional")
    public String getTablaNutricionalJson() {
        return tablaNutricionalJson;
    }

    public void setTablaNutricionalJson(String tablaNutricionalJson) {
        this.tablaNutricionalJson = tablaNutricionalJson;
    }

    @DynamoDbAttribute("precio_venta")
    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public void setPrecioVenta(BigDecimal precioVenta) {
        this.precioVenta = precioVenta;
    }

    @DynamoDbAttribute("costo_adquisicion")
    public BigDecimal getCostoAdquisicion() {
        return costoAdquisicion;
    }

    public void setCostoAdquisicion(BigDecimal costoAdquisicion) {
        this.costoAdquisicion = costoAdquisicion;
    }

    @DynamoDbAttribute("margen_bruto")
    public BigDecimal getMargenBruto() {
        return margenBruto;
    }

    public void setMargenBruto(BigDecimal margenBruto) {
        this.margenBruto = margenBruto;
    }

    @DynamoDbAttribute("margen_porcentaje")
    public BigDecimal getMargenPorcentaje() {
        return margenPorcentaje;
    }

    public void setMargenPorcentaje(BigDecimal margenPorcentaje) {
        this.margenPorcentaje = margenPorcentaje;
    }

    @DynamoDbAttribute("estado")
    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @DynamoDbAttribute("imagen_key")
    public String getImagenKey() {
        return imagenKey;
    }

    public void setImagenKey(String imagenKey) {
        this.imagenKey = imagenKey;
    }

    @DynamoDbAttribute("creado_en")
    public String getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(String creadoEn) {
        this.creadoEn = creadoEn;
    }

    @DynamoDbAttribute("actualizado_en")
    public String getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(String actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
