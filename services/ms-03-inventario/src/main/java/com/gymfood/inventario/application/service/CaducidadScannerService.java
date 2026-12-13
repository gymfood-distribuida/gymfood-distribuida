package com.gymfood.inventario.application.service;

import com.gymfood.inventario.domain.model.AlertaCaducidad;
import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.model.ResumenEscaneoCaducidad;
import com.gymfood.inventario.domain.port.in.EscanearCaducidadUseCase;
import com.gymfood.inventario.domain.port.out.CaducidadNotificationPort;
import com.gymfood.inventario.domain.port.out.LoteInventarioRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Escaneo preventivo de caducidad (RF-04) conectado a ms-08-notificaciones / n8n.
 */
@Service
public class CaducidadScannerService implements EscanearCaducidadUseCase {

    private static final Logger log = LoggerFactory.getLogger(CaducidadScannerService.class);

    private final LoteInventarioRepositoryPort loteRepository;
    private final CaducidadNotificationPort notificationPort;
    private final int diasAlerta;

    public CaducidadScannerService(
            LoteInventarioRepositoryPort loteRepository,
            CaducidadNotificationPort notificationPort,
            @Value("${inventario.caducidad.dias-alerta:30}") int diasAlerta
    ) {
        this.loteRepository = loteRepository;
        this.notificationPort = notificationPort;
        this.diasAlerta = diasAlerta;
    }

    @Scheduled(cron = "${inventario.caducidad.cron:0 0 8 * * *}")
    public void ejecutarEscaneoProgramado() {
        log.info("Iniciando escaneo programado de caducidad (umbral <= {} dias)", diasAlerta);
        ResumenEscaneoCaducidad resumen = escanearLotesProximosAVencer();
        log.info(
                "Escaneo programado finalizado: {} lotes proximos a vencer, {} alertas enviadas, {} fallidas",
                resumen.totalLotesProximosVencer(),
                resumen.alertasEnviadas(),
                resumen.alertasFallidas()
        );
    }

    @Override
    public ResumenEscaneoCaducidad escanearLotesProximosAVencer() {
        LocalDate hoy = LocalDate.now();
        List<LoteInventario> lotesDetectados = marcarLotesProximosVencer(hoy);

        List<AlertaCaducidad> alertas = new ArrayList<>(lotesDetectados.size());
        int enviadas = 0;
        int fallidas = 0;

        for (LoteInventario lote : lotesDetectados) {
            AlertaCaducidad alerta = new AlertaCaducidad(
                    lote.getProductoId(),
                    lote.getNombreProducto(),
                    lote.getNumeroLote(),
                    lote.getCantidadDisponible(),
                    lote.getFechaVencimiento(),
                    lote.diasRestantes(hoy)
            );
            alertas.add(alerta);

            try {
                notificationPort.enviarAlertaCaducidad(alerta);
                enviadas++;
            } catch (Exception ex) {
                fallidas++;
                log.warn(
                        "Error enviando alerta de caducidad para producto {} lote {}: {}",
                        lote.getProductoId(), lote.getNumeroLote(), ex.getMessage()
                );
            }
        }

        return new ResumenEscaneoCaducidad(lotesDetectados.size(), enviadas, fallidas, alertas);
    }

    @Transactional
    protected List<LoteInventario> marcarLotesProximosVencer(LocalDate hoy) {
        LocalDate fechaLimite = hoy.plusDays(diasAlerta);
        List<LoteInventario> lotes = loteRepository.findLotesProximosAVencer(fechaLimite);
        if (lotes.isEmpty()) {
            return List.of();
        }
        for (LoteInventario lote : lotes) {
            lote.marcarProximoVencerSiAplica(hoy, diasAlerta);
        }
        return loteRepository.saveAll(lotes);
    }
}
