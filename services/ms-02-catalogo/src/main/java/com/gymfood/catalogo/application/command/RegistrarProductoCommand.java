package com.gymfood.catalogo.application.command;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.RolUsuario;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/**
 * Comando CQRS para registrar un nuevo producto o reactivar uno AGOTADO_HISTORICO.
 */
public record RegistrarProductoCommand(
        String nombre,
        String descripcion,
        CategoriaProducto categoria,
        Map<String, Object> tablaNutricional,
        BigDecimal precioVenta,
        BigDecimal costoAdquisicion,
        String motivo,
        ImagenArchivoCommandData imagen,
        Set<RolUsuario> rolesUsuario
) {
}
