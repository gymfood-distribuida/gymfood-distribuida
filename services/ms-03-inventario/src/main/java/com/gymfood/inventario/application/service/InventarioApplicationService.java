package com.gymfood.inventario.application.service;

import com.gymfood.inventario.application.service.InventarioTransactionalService.RegistroLoteTxResult;
import com.gymfood.inventario.domain.model.EstadoProductoCatalogo;
import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.model.ResultadoReserva;
import com.gymfood.inventario.domain.model.SaldoProducto;
import com.gymfood.inventario.domain.model.StockProductoView;
import com.gymfood.inventario.domain.port.in.ConsultarInventarioUseCase;
import com.gymfood.inventario.domain.port.in.RegistrarLoteUseCase;
import com.gymfood.inventario.domain.port.in.ReservarStockUseCase;
import com.gymfood.inventario.domain.port.out.CatalogoNotificationPort;
import com.gymfood.inventario.domain.port.out.DistributedLockPort;
import com.gymfood.inventario.domain.port.out.LoteInventarioRepositoryPort;
import com.gymfood.inventario.domain.port.out.SaldoProductoRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InventarioApplicationService
        implements ConsultarInventarioUseCase, RegistrarLoteUseCase, ReservarStockUseCase {

    private static final Logger log = LoggerFactory.getLogger(InventarioApplicationService.class);
    private static final String LOCK_PREFIX = "lock:inventario:";

    private final InventarioTransactionalService transactionalService;
    private final SaldoProductoRepositoryPort saldoRepository;
    private final LoteInventarioRepositoryPort loteRepository;
    private final DistributedLockPort distributedLock;
    private final CatalogoNotificationPort catalogoNotification;
    private final int diasAlertaCaducidad;

    public InventarioApplicationService(
            InventarioTransactionalService transactionalService,
            SaldoProductoRepositoryPort saldoRepository,
            LoteInventarioRepositoryPort loteRepository,
            DistributedLockPort distributedLock,
            CatalogoNotificationPort catalogoNotification,
            @Value("${inventario.caducidad.dias-alerta:30}") int diasAlertaCaducidad
    ) {
        this.transactionalService = transactionalService;
        this.saldoRepository = saldoRepository;
        this.loteRepository = loteRepository;
        this.distributedLock = distributedLock;
        this.catalogoNotification = catalogoNotification;
        this.diasAlertaCaducidad = diasAlertaCaducidad;
    }

    @Override
    @Transactional(readOnly = true)
    public StockProductoView consultarStock(String productoId, boolean incluirStockFisico) {
        SaldoProducto saldo = saldoRepository.findByProductoId(productoId)
                .orElseGet(() -> SaldoProducto.crearNuevo(productoId, productoId));

        boolean tieneProximosVencer = loteRepository.existsProximoAVencerByProductoId(
                productoId,
                LocalDate.now().plusDays(diasAlertaCaducidad)
        );

        return new StockProductoView(
                productoId,
                saldo.calcularStockWeb(),
                tieneProximosVencer,
                incluirStockFisico ? saldo.getStockFisicoTotal() : null
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Integer> consultarStockWebPorIds(List<String> productoIds) {
        if (productoIds == null || productoIds.isEmpty()) {
            return Map.of();
        }
        List<String> idsLimpios = productoIds.stream()
                .filter(id -> id != null && !id.isBlank())
                .map(String::trim)
                .distinct()
                .toList();

        if (idsLimpios.isEmpty()) {
            return Map.of();
        }

        Map<String, Integer> stockPorId = saldoRepository.findByProductoIdIn(idsLimpios).stream()
                .collect(Collectors.toMap(
                        SaldoProducto::getProductoId,
                        SaldoProducto::calcularStockWeb
                ));

        Map<String, Integer> resultado = new LinkedHashMap<>();
        for (String id : idsLimpios) {
            resultado.put(id, stockPorId.getOrDefault(id, 0));
        }
        return resultado;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoteInventario> listarLotesPorProducto(String productoId) {
        return loteRepository.findByProductoIdOrderByFechaVencimientoAsc(productoId);
    }

    @Override
    public LoteInventario registrarIngresoLote(RegistrarLoteCommand command) {
        RegistroLoteTxResult txResult = distributedLock.executeWithLock(
                LOCK_PREFIX + command.productoId(),
                () -> transactionalService.registrarIngresoTx(command)
        );

        if (txResult.reactivarCatalogo()) {
            notificarEstadoCatalogoTolerante(command.productoId(), EstadoProductoCatalogo.ACTIVO);
        }

        return txResult.lote();
    }

    @Override
    public ResultadoReserva reservarStock(ReservarStockCommand command) {
        ResultadoReserva resultado = distributedLock.executeWithLock(
                LOCK_PREFIX + command.productoId(),
                () -> transactionalService.reservarStockTx(command)
        );

        if (resultado.stockFisicoRestante() == 0) {
            notificarEstadoCatalogoTolerante(command.productoId(), EstadoProductoCatalogo.AGOTADO_HISTORICO);
        }

        return resultado;
    }

    private void notificarEstadoCatalogoTolerante(String productoId, EstadoProductoCatalogo estado) {
        try {
            catalogoNotification.notificarEstadoProducto(productoId, estado);
        } catch (Exception ex) {
            log.warn(
                    "No se pudo notificar estado {} a ms-02-catalogo para producto {}: {}",
                    estado, productoId, ex.getMessage()
            );
        }
    }
}
