package com.gymfood.inventario.application.service;

import com.gymfood.inventario.domain.model.DetalleLoteDescontado;
import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.model.ResultadoReserva;
import com.gymfood.inventario.domain.model.SaldoProducto;
import com.gymfood.inventario.domain.port.in.RegistrarLoteUseCase.RegistrarLoteCommand;
import com.gymfood.inventario.domain.port.in.ReservarStockUseCase.ReservarStockCommand;
import com.gymfood.inventario.domain.port.out.LoteInventarioRepositoryPort;
import com.gymfood.inventario.domain.port.out.SaldoProductoRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Ejecuta operaciones transaccionales de inventario dentro de limites ACID claros,
 * permitiendo que el candado distribuido externo envuelva toda la transaccion.
 */
@Service
public class InventarioTransactionalService {

    private final SaldoProductoRepositoryPort saldoRepository;
    private final LoteInventarioRepositoryPort loteRepository;

    public InventarioTransactionalService(
            SaldoProductoRepositoryPort saldoRepository,
            LoteInventarioRepositoryPort loteRepository
    ) {
        this.saldoRepository = saldoRepository;
        this.loteRepository = loteRepository;
    }

    @Transactional
    public RegistroLoteTxResult registrarIngresoTx(RegistrarLoteCommand command) {
        SaldoProducto saldo = saldoRepository.findByProductoId(command.productoId())
                .orElseGet(() -> SaldoProducto.crearNuevo(command.productoId(), command.nombreProducto()));

        boolean estabaAgotado = saldo.getStockFisicoTotal() == 0;
        saldo.sumarStock(command.cantidad(), command.nombreProducto());
        saldoRepository.save(saldo);

        LoteInventario lote = LoteInventario.nuevoIngreso(
                command.productoId(),
                command.nombreProducto(),
                command.numeroLote(),
                command.cantidad(),
                command.fechaVencimiento()
        );
        LoteInventario loteGuardado = loteRepository.save(lote);

        return new RegistroLoteTxResult(loteGuardado, estabaAgotado && saldo.getStockFisicoTotal() > 0);
    }

    @Transactional
    public ResultadoReserva reservarStockTx(ReservarStockCommand command) {
        SaldoProducto saldo = saldoRepository.findByProductoId(command.productoId())
                .orElseGet(() -> SaldoProducto.crearNuevo(command.productoId(), command.productoId()));

        saldo.descontar(command.cantidad(), command.canal());

        List<LoteInventario> lotesOrdenadosFefo = loteRepository.findLotesConsumiblesFefo(command.productoId());
        List<LoteInventario> lotesModificados = new ArrayList<>();
        List<DetalleLoteDescontado> detalleDescuentos = new ArrayList<>();

        int pendiente = command.cantidad();
        for (LoteInventario lote : lotesOrdenadosFefo) {
            if (pendiente == 0) {
                break;
            }
            int consumido = lote.consumir(pendiente);
            if (consumido > 0) {
                pendiente -= consumido;
                lotesModificados.add(lote);
                detalleDescuentos.add(new DetalleLoteDescontado(
                        lote.getLoteId(),
                        lote.getNumeroLote(),
                        consumido,
                        lote.getFechaVencimiento()
                ));
            }
        }

        if (pendiente > 0) {
            throw new IllegalStateException(
                    "Inconsistencia de inventario: saldo fisico disponible pero lotes insuficientes para " + command.productoId()
            );
        }

        loteRepository.saveAll(lotesModificados);
        SaldoProducto saldoActualizado = saldoRepository.save(saldo);

        return new ResultadoReserva(
                saldoActualizado.getProductoId(),
                command.canal(),
                command.cantidad(),
                saldoActualizado.getStockFisicoTotal(),
                saldoActualizado.calcularStockWeb(),
                detalleDescuentos
        );
    }

    public record RegistroLoteTxResult(LoteInventario lote, boolean reactivarCatalogo) {
    }
}
