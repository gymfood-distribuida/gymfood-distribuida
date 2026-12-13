package com.gymfood.inventario.domain.port.in;

import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.model.StockProductoView;

import java.util.List;
import java.util.Map;

public interface ConsultarInventarioUseCase {

    StockProductoView consultarStock(String productoId, boolean incluirStockFisico);

    Map<String, Integer> consultarStockWebPorIds(List<String> productoIds);

    List<LoteInventario> listarLotesPorProducto(String productoId);
}
