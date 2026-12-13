package com.gymfood.inventario;

import com.gymfood.inventario.application.service.InventarioApplicationService;
import com.gymfood.inventario.application.service.InventarioTransactionalService;
import com.gymfood.inventario.domain.exception.StockInsuficienteException;
import com.gymfood.inventario.domain.model.CanalVenta;
import com.gymfood.inventario.domain.model.EstadoLote;
import com.gymfood.inventario.domain.model.EstadoProductoCatalogo;
import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.model.ResultadoReserva;
import com.gymfood.inventario.domain.model.SaldoProducto;
import com.gymfood.inventario.domain.port.in.RegistrarLoteUseCase.RegistrarLoteCommand;
import com.gymfood.inventario.domain.port.in.ReservarStockUseCase.ReservarStockCommand;
import com.gymfood.inventario.domain.port.out.CatalogoNotificationPort;
import com.gymfood.inventario.domain.port.out.DistributedLockPort;
import com.gymfood.inventario.domain.port.out.LoteInventarioRepositoryPort;
import com.gymfood.inventario.domain.port.out.SaldoProductoRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class InventarioDomainAndFefoTest {

    private InMemorySaldoRepo saldoRepo;
    private InMemoryLoteRepo loteRepo;
    private CatalogoNotificationPort catalogoPort;
    private InventarioApplicationService service;

    @BeforeEach
    void setUp() {
        saldoRepo = new InMemorySaldoRepo();
        loteRepo = new InMemoryLoteRepo();
        catalogoPort = mock(CatalogoNotificationPort.class);
        DistributedLockPort directLock = new DistributedLockPort() {
            @Override
            public <T> T executeWithLock(String lockKey, Supplier<T> action) {
                return action.get();
            }
        };
        var txService = new InventarioTransactionalService(saldoRepo, loteRepo);
        service = new InventarioApplicationService(txService, saldoRepo, loteRepo, directLock, catalogoPort, 30);
    }

    @Test
    @DisplayName("RN-01: Calcula Stock_Web = max(0, Stock_Fisico - 1) y reserva la ultima unidad solo para POS")
    void bufferOmnicanalReservaUltimaUnidadParaPos() {
        SaldoProducto cero = new SaldoProducto("P1", "Proteina Whey", 0, 0L, Instant.now());
        assertEquals(0, cero.calcularStockWeb());

        service.registrarIngresoLote(new RegistrarLoteCommand(
                "P1", "Proteina Whey", "LOTE-001", 3, LocalDate.now().plusDays(60)
        ));

        var stockPublico = service.consultarStock("P1", true);
        assertEquals(3, stockPublico.stockFisico());
        assertEquals(2, stockPublico.stockWeb());

        // En WEB solo puede reservar 2 unidades (dejando 1 unidad fisica para mostrador/POS)
        StockInsuficienteException ex = assertThrows(
                StockInsuficienteException.class,
                () -> service.reservarStock(new ReservarStockCommand("P1", 3, CanalVenta.WEB))
        );
        assertEquals(3, ex.getStockFisico());
        assertEquals(2, ex.getStockWeb());

        // Reserva de 2 unidades por WEB exitosa -> queda 1 unidad fisica y 0 disponible web
        ResultadoReserva reservaWeb = service.reservarStock(new ReservarStockCommand("P1", 2, CanalVenta.WEB));
        assertEquals(1, reservaWeb.stockFisicoRestante());
        assertEquals(0, reservaWeb.stockWebRestante());

        // La ultima unidad no puede reservarse ni por WEB ni por MOBILE
        assertThrows(
                StockInsuficienteException.class,
                () -> service.reservarStock(new ReservarStockCommand("P1", 1, CanalVenta.MOBILE))
        );

        // Pero SI puede reservarse por POS (mostrador), llevando stockFisico a 0 y notificando AGOTADO_HISTORICO
        ResultadoReserva reservaPos = service.reservarStock(new ReservarStockCommand("P1", 1, CanalVenta.POS));
        assertEquals(0, reservaPos.stockFisicoRestante());
        assertEquals(0, reservaPos.stockWebRestante());
        verify(catalogoPort).notificarEstadoProducto("P1", EstadoProductoCatalogo.AGOTADO_HISTORICO);
    }

    @Test
    @DisplayName("RN-02: Descuento FEFO estricto consume primero el lote con fecha de vencimiento mas cercana")
    void descuentoEstrictoFefoConsumeLoteMasProximoAVencer() {
        LocalDate hoy = LocalDate.now();
        service.registrarIngresoLote(new RegistrarLoteCommand(
                "P2", "Barra Energetica", "LOTE-LEJANO", 5, hoy.plusDays(90)
        ));
        service.registrarIngresoLote(new RegistrarLoteCommand(
                "P2", "Barra Energetica", "LOTE-CERCANO", 3, hoy.plusDays(15)
        ));
        service.registrarIngresoLote(new RegistrarLoteCommand(
                "P2", "Barra Energetica", "LOTE-MEDIO", 4, hoy.plusDays(45)
        ));

        // Total fisico = 12, stockWeb = 11. Reservamos 5 unidades por WEB: debe agotar LOTE-CERCANO (3) y tomar 2 de LOTE-MEDIO
        ResultadoReserva resultado = service.reservarStock(new ReservarStockCommand("P2", 5, CanalVenta.WEB));

        assertEquals(2, resultado.lotesDescontados().size());
        assertEquals("LOTE-CERCANO", resultado.lotesDescontados().get(0).numeroLote());
        assertEquals(3, resultado.lotesDescontados().get(0).cantidadDescontada());
        assertEquals("LOTE-MEDIO", resultado.lotesDescontados().get(1).numeroLote());
        assertEquals(2, resultado.lotesDescontados().get(1).cantidadDescontada());

        List<LoteInventario> lotes = service.listarLotesPorProducto("P2");
        assertEquals(EstadoLote.AGOTADO, lotes.get(0).getEstado());
        assertEquals(0, lotes.get(0).getCantidadDisponible());
        assertEquals(2, lotes.get(1).getCantidadDisponible());
        assertEquals(5, lotes.get(2).getCantidadDisponible());
    }

    private static class InMemorySaldoRepo implements SaldoProductoRepositoryPort {
        private final Map<String, SaldoProducto> data = new HashMap<>();

        @Override
        public Optional<SaldoProducto> findByProductoId(String productoId) {
            return Optional.ofNullable(data.get(productoId));
        }

        @Override
        public List<SaldoProducto> findByProductoIdIn(java.util.Collection<String> productoIds) {
            return productoIds.stream().map(data::get).filter(java.util.Objects::nonNull).toList();
        }

        @Override
        public SaldoProducto save(SaldoProducto saldo) {
            data.put(saldo.getProductoId(), saldo);
            return saldo;
        }
    }

    private static class InMemoryLoteRepo implements LoteInventarioRepositoryPort {
        private final Map<UUID, LoteInventario> data = new HashMap<>();

        @Override
        public LoteInventario save(LoteInventario lote) {
            data.put(lote.getLoteId(), lote);
            return lote;
        }

        @Override
        public List<LoteInventario> saveAll(List<LoteInventario> lotes) {
            lotes.forEach(this::save);
            return new ArrayList<>(lotes);
        }

        @Override
        public List<LoteInventario> findByProductoIdOrderByFechaVencimientoAsc(String productoId) {
            return data.values().stream()
                    .filter(l -> l.getProductoId().equals(productoId))
                    .sorted(Comparator.comparing(LoteInventario::getFechaVencimiento))
                    .toList();
        }

        @Override
        public List<LoteInventario> findLotesConsumiblesFefo(String productoId) {
            return data.values().stream()
                    .filter(l -> l.getProductoId().equals(productoId))
                    .filter(l -> l.getCantidadDisponible() > 0 && l.getEstado() != EstadoLote.AGOTADO)
                    .sorted(Comparator.comparing(LoteInventario::getFechaVencimiento)
                            .thenComparing(LoteInventario::getFechaIngreso))
                    .toList();
        }

        @Override
        public List<LoteInventario> findLotesProximosAVencer(LocalDate fechaLimite) {
            return data.values().stream()
                    .filter(l -> l.getCantidadDisponible() > 0 && !l.getFechaVencimiento().isAfter(fechaLimite))
                    .sorted(Comparator.comparing(LoteInventario::getFechaVencimiento))
                    .toList();
        }

        @Override
        public boolean existsProximoAVencerByProductoId(String productoId, LocalDate fechaLimite) {
            return data.values().stream()
                    .anyMatch(l -> l.getProductoId().equals(productoId)
                            && l.getCantidadDisponible() > 0
                            && (l.getEstado() == EstadoLote.PROXIMO_VENCER
                            || !l.getFechaVencimiento().isAfter(fechaLimite)));
        }
    }
}
