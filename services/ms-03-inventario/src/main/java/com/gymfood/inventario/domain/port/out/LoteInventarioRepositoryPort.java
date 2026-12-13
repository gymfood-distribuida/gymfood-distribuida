package com.gymfood.inventario.domain.port.out;

import com.gymfood.inventario.domain.model.LoteInventario;

import java.time.LocalDate;
import java.util.List;

public interface LoteInventarioRepositoryPort {

    LoteInventario save(LoteInventario lote);

    List<LoteInventario> saveAll(List<LoteInventario> lotes);

    List<LoteInventario> findByProductoIdOrderByFechaVencimientoAsc(String productoId);

    List<LoteInventario> findLotesConsumiblesFefo(String productoId);

    List<LoteInventario> findLotesProximosAVencer(LocalDate fechaLimite);

    boolean existsProximoAVencerByProductoId(String productoId, LocalDate fechaLimite);
}
