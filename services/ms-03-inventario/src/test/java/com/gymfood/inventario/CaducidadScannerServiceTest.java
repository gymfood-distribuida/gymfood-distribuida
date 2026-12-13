package com.gymfood.inventario;

import com.gymfood.inventario.application.service.CaducidadScannerService;
import com.gymfood.inventario.domain.model.AlertaCaducidad;
import com.gymfood.inventario.domain.model.EstadoLote;
import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.model.ResumenEscaneoCaducidad;
import com.gymfood.inventario.domain.port.out.CaducidadNotificationPort;
import com.gymfood.inventario.domain.port.out.LoteInventarioRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CaducidadScannerServiceTest {

    @Test
    @DisplayName("RF-04: Detecta lotes con vencimiento <= 30 dias, los marca PROXIMO_VENCER y envia alertas a ms-08")
    void detectaLotesProximosAVencerYEnviaAlertas() {
        LoteInventarioRepositoryPort loteRepo = mock(LoteInventarioRepositoryPort.class);
        CaducidadNotificationPort notificationPort = mock(CaducidadNotificationPort.class);
        CaducidadScannerService scanner = new CaducidadScannerService(loteRepo, notificationPort, 30);

        LocalDate hoy = LocalDate.now();
        LoteInventario lotePorVencer = new LoteInventario(
                UUID.randomUUID(), "PROD-10", "Creatina Monohidratada", "L-10",
                10, 4, hoy.plusDays(12), Instant.now(), EstadoLote.ACTIVO
        );
        LoteInventario loteMuyProximo = new LoteInventario(
                UUID.randomUUID(), "PROD-11", "Aminoacidos BCAA", "L-11",
                8, 2, hoy.plusDays(29), Instant.now(), EstadoLote.ACTIVO
        );

        when(loteRepo.findLotesProximosAVencer(hoy.plusDays(30)))
                .thenReturn(List.of(lotePorVencer, loteMuyProximo));
        when(loteRepo.saveAll(anyList())).thenAnswer(inv -> new ArrayList<>(inv.getArgument(0)));
        doNothing().when(notificationPort).enviarAlertaCaducidad(any(AlertaCaducidad.class));

        ResumenEscaneoCaducidad resumen = scanner.escanearLotesProximosAVencer();

        assertEquals(2, resumen.totalLotesProximosVencer());
        assertEquals(2, resumen.alertasEnviadas());
        assertEquals(0, resumen.alertasFallidas());
        assertEquals(EstadoLote.PROXIMO_VENCER, lotePorVencer.getEstado());
        assertEquals(EstadoLote.PROXIMO_VENCER, loteMuyProximo.getEstado());
        assertEquals(12L, resumen.alertas().get(0).diasRestantes());
        verify(notificationPort, times(2)).enviarAlertaCaducidad(any(AlertaCaducidad.class));
    }

    @Test
    @DisplayName("RF-04: Si una notificacion falla, continua enviando las restantes y contabiliza alertasFallidas")
    void toleranteAFallosSiNotificacionIndividualFalla() {
        LoteInventarioRepositoryPort loteRepo = mock(LoteInventarioRepositoryPort.class);
        CaducidadNotificationPort notificationPort = mock(CaducidadNotificationPort.class);
        CaducidadScannerService scanner = new CaducidadScannerService(loteRepo, notificationPort, 30);

        LocalDate hoy = LocalDate.now();
        LoteInventario lote1 = LoteInventario.nuevoIngreso("P1", "Prod 1", "L1", 5, hoy.plusDays(5));
        LoteInventario lote2 = LoteInventario.nuevoIngreso("P2", "Prod 2", "L2", 5, hoy.plusDays(10));

        when(loteRepo.findLotesProximosAVencer(hoy.plusDays(30))).thenReturn(List.of(lote1, lote2));
        when(loteRepo.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("ms-08 temporalmente no disponible"))
                .doNothing()
                .when(notificationPort).enviarAlertaCaducidad(any(AlertaCaducidad.class));

        ResumenEscaneoCaducidad resumen = scanner.escanearLotesProximosAVencer();

        assertEquals(2, resumen.totalLotesProximosVencer());
        assertEquals(1, resumen.alertasEnviadas());
        assertEquals(1, resumen.alertasFallidas());
    }
}
