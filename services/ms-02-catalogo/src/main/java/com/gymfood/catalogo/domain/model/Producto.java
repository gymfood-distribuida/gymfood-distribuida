package com.gymfood.catalogo.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Entidad raíz de dominio que representa un producto del catálogo GymFood.
 */
public class Producto {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern MULTI_WHITESPACE = Pattern.compile("\\s+");

    private final UUID productoId;
    private String nombre;
    private String nombreNormalizado;
    private String descripcion;
    private CategoriaProducto categoria;
    private Map<String, Object> tablaNutricional;
    private BigDecimal precioVenta;
    private BigDecimal costoAdquisicion;
    private BigDecimal margenBruto;
    private BigDecimal margenPorcentaje;
    private EstadoProducto estado;
    private String imagenKey;
    private final Instant creadoEn;
    private Instant actualizadoEn;

    private Producto(
            UUID productoId,
            String nombre,
            String nombreNormalizado,
            String descripcion,
            CategoriaProducto categoria,
            Map<String, Object> tablaNutricional,
            BigDecimal precioVenta,
            BigDecimal costoAdquisicion,
            BigDecimal margenBruto,
            BigDecimal margenPorcentaje,
            EstadoProducto estado,
            String imagenKey,
            Instant creadoEn,
            Instant actualizadoEn
    ) {
        this.productoId = Objects.requireNonNull(productoId, "productoId es obligatorio");
        this.nombre = Objects.requireNonNull(nombre, "nombre es obligatorio");
        this.nombreNormalizado = Objects.requireNonNull(nombreNormalizado, "nombreNormalizado es obligatorio");
        this.descripcion = descripcion;
        this.categoria = Objects.requireNonNull(categoria, "categoria es obligatoria");
        this.tablaNutricional = tablaNutricional == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(tablaNutricional));
        this.precioVenta = precioVenta.setScale(2, RoundingMode.HALF_UP);
        this.costoAdquisicion = costoAdquisicion.setScale(2, RoundingMode.HALF_UP);
        this.margenBruto = margenBruto.setScale(2, RoundingMode.HALF_UP);
        this.margenPorcentaje = margenPorcentaje.setScale(2, RoundingMode.HALF_UP);
        this.estado = Objects.requireNonNull(estado, "estado es obligatorio");
        this.imagenKey = (imagenKey == null || imagenKey.isBlank()) ? null : imagenKey.trim();
        this.creadoEn = Objects.requireNonNull(creadoEn, "creadoEn es obligatorio");
        this.actualizadoEn = Objects.requireNonNull(actualizadoEn, "actualizadoEn es obligatorio");
    }

    public static Producto crearNuevo(
            String nombre,
            String descripcion,
            CategoriaProducto categoria,
            Map<String, Object> tablaNutricional,
            BigDecimal precioVenta,
            BigDecimal costoAdquisicion,
            CalculoMargen calculoMargen,
            String imagenKey,
            Instant ahora
    ) {
        String nombreLimpio = nombre.trim();
        return new Producto(
                UUID.randomUUID(),
                nombreLimpio,
                normalizarNombre(nombreLimpio),
                descripcion,
                categoria,
                tablaNutricional,
                precioVenta,
                costoAdquisicion,
                calculoMargen.margenBruto(),
                calculoMargen.margenPorcentaje(),
                EstadoProducto.ACTIVO,
                imagenKey,
                ahora,
                ahora
        );
    }

    public static Producto reconstituir(
            UUID productoId,
            String nombre,
            String nombreNormalizado,
            String descripcion,
            CategoriaProducto categoria,
            Map<String, Object> tablaNutricional,
            BigDecimal precioVenta,
            BigDecimal costoAdquisicion,
            BigDecimal margenBruto,
            BigDecimal margenPorcentaje,
            EstadoProducto estado,
            String imagenKey,
            Instant creadoEn,
            Instant actualizadoEn
    ) {
        return new Producto(
                productoId,
                nombre,
                nombreNormalizado,
                descripcion,
                categoria,
                tablaNutricional,
                precioVenta,
                costoAdquisicion,
                margenBruto,
                margenPorcentaje,
                estado,
                imagenKey,
                creadoEn,
                actualizadoEn
        );
    }

    /**
     * Normaliza un nombre de producto para búsquedas y detección de duplicados históricos.
     */
    public static String normalizarNombre(String nombre) {
        if (nombre == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(nombre.trim(), Normalizer.Form.NFD);
        String sinTildes = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        return MULTI_WHITESPACE.matcher(sinTildes.toLowerCase(Locale.ROOT)).replaceAll(" ").trim();
    }

    /**
     * Reactiva y actualiza un producto que figuraba como AGOTADO_HISTORICO.
     */
    public void reactivarYActualizar(
            String nombre,
            String descripcion,
            CategoriaProducto categoria,
            Map<String, Object> tablaNutricional,
            BigDecimal precioVenta,
            BigDecimal costoAdquisicion,
            CalculoMargen calculoMargen,
            String nuevaImagenKey,
            Instant ahora
    ) {
        this.nombre = nombre.trim();
        this.nombreNormalizado = normalizarNombre(this.nombre);
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.tablaNutricional = tablaNutricional == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(tablaNutricional));
        this.precioVenta = precioVenta.setScale(2, RoundingMode.HALF_UP);
        this.costoAdquisicion = costoAdquisicion.setScale(2, RoundingMode.HALF_UP);
        this.margenBruto = calculoMargen.margenBruto().setScale(2, RoundingMode.HALF_UP);
        this.margenPorcentaje = calculoMargen.margenPorcentaje().setScale(2, RoundingMode.HALF_UP);
        this.estado = EstadoProducto.ACTIVO;
        if (nuevaImagenKey != null && !nuevaImagenKey.isBlank()) {
            this.imagenKey = nuevaImagenKey.trim();
        }
        this.actualizadoEn = ahora;
    }

    public void actualizarPrecio(
            BigDecimal nuevoPrecioVenta,
            BigDecimal nuevoCostoAdquisicion,
            CalculoMargen calculoMargen,
            Instant ahora
    ) {
        this.precioVenta = nuevoPrecioVenta.setScale(2, RoundingMode.HALF_UP);
        this.costoAdquisicion = nuevoCostoAdquisicion.setScale(2, RoundingMode.HALF_UP);
        this.margenBruto = calculoMargen.margenBruto().setScale(2, RoundingMode.HALF_UP);
        this.margenPorcentaje = calculoMargen.margenPorcentaje().setScale(2, RoundingMode.HALF_UP);
        this.actualizadoEn = ahora;
    }

    public void actualizarImagenKey(String imagenKey, Instant ahora) {
        this.imagenKey = (imagenKey == null || imagenKey.isBlank()) ? null : imagenKey.trim();
        this.actualizadoEn = ahora;
    }

    public void cambiarEstado(EstadoProducto nuevoEstado, Instant ahora) {
        this.estado = Objects.requireNonNull(nuevoEstado, "nuevoEstado es obligatorio");
        this.actualizadoEn = ahora;
    }

    public UUID getProductoId() {
        return productoId;
    }

    public String getNombre() {
        return nombre;
    }

    public String getNombreNormalizado() {
        return nombreNormalizado;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public CategoriaProducto getCategoria() {
        return categoria;
    }

    public Map<String, Object> getTablaNutricional() {
        return tablaNutricional;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public BigDecimal getCostoAdquisicion() {
        return costoAdquisicion;
    }

    public BigDecimal getMargenBruto() {
        return margenBruto;
    }

    public BigDecimal getMargenPorcentaje() {
        return margenPorcentaje;
    }

    public EstadoProducto getEstado() {
        return estado;
    }

    public String getImagenKey() {
        return imagenKey;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public Instant getActualizadoEn() {
        return actualizadoEn;
    }
}
