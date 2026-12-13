package com.gymfood.inventario.infrastructure.in.web;

import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.model.ResultadoReserva;
import com.gymfood.inventario.domain.model.StockProductoView;
import com.gymfood.inventario.domain.port.in.ConsultarInventarioUseCase;
import com.gymfood.inventario.domain.port.in.EscanearCaducidadUseCase;
import com.gymfood.inventario.domain.port.in.RegistrarLoteUseCase;
import com.gymfood.inventario.domain.port.in.RegistrarLoteUseCase.RegistrarLoteCommand;
import com.gymfood.inventario.domain.port.in.ReservarStockUseCase;
import com.gymfood.inventario.domain.port.in.ReservarStockUseCase.ReservarStockCommand;
import com.gymfood.inventario.infrastructure.in.web.dto.LoteResponse;
import com.gymfood.inventario.infrastructure.in.web.dto.RegistrarLoteRequest;
import com.gymfood.inventario.infrastructure.in.web.dto.ReservarStockRequest;
import com.gymfood.inventario.infrastructure.in.web.dto.ReservarStockResponse;
import com.gymfood.inventario.infrastructure.in.web.dto.ResumenEscaneoResponse;
import com.gymfood.inventario.infrastructure.in.web.dto.StockPublicoResponse;
import com.gymfood.inventario.infrastructure.in.web.dto.StockStaffResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/inventario")
public class InventarioController {

    private final ConsultarInventarioUseCase consultarInventario;
    private final RegistrarLoteUseCase registrarLote;
    private final ReservarStockUseCase reservarStock;
    private final EscanearCaducidadUseCase escanearCaducidad;

    public InventarioController(
            ConsultarInventarioUseCase consultarInventario,
            RegistrarLoteUseCase registrarLote,
            ReservarStockUseCase reservarStock,
            EscanearCaducidadUseCase escanearCaducidad
    ) {
        this.consultarInventario = consultarInventario;
        this.registrarLote = registrarLote;
        this.reservarStock = reservarStock;
        this.escanearCaducidad = escanearCaducidad;
    }

    @GetMapping("/stock/{productoId}")
    public ResponseEntity<Object> consultarStockProducto(
            @PathVariable String productoId,
            Authentication authentication
    ) {
        boolean incluirStockFisico = esPersonalAutorizado(authentication);
        StockProductoView view = consultarInventario.consultarStock(productoId, incluirStockFisico);

        if (incluirStockFisico) {
            return ResponseEntity.ok(new StockStaffResponse(
                    view.productoId(),
                    view.stockWeb(),
                    view.tieneLotesProximosVencer(),
                    view.stockFisico() != null ? view.stockFisico() : 0
            ));
        }

        return ResponseEntity.ok(new StockPublicoResponse(
                view.productoId(),
                view.stockWeb(),
                view.tieneLotesProximosVencer()
        ));
    }

    @GetMapping("/stock")
    public ResponseEntity<Map<String, Integer>> consultarStockBatch(
            @RequestParam(name = "ids") List<String> ids
    ) {
        return ResponseEntity.ok(consultarInventario.consultarStockWebPorIds(ids));
    }

    @GetMapping("/productos/{productoId}/lotes")
    public ResponseEntity<List<LoteResponse>> listarLotes(@PathVariable String productoId) {
        List<LoteResponse> lotes = consultarInventario.listarLotesPorProducto(productoId).stream()
                .map(LoteResponse::fromDomain)
                .toList();
        return ResponseEntity.ok(lotes);
    }

    @PostMapping("/lotes")
    public ResponseEntity<LoteResponse> registrarIngresoLote(@Valid @RequestBody RegistrarLoteRequest request) {
        LoteInventario creado = registrarLote.registrarIngresoLote(new RegistrarLoteCommand(
                request.productoId(),
                request.nombreProducto(),
                request.numeroLote(),
                request.cantidad(),
                request.fechaVencimiento()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(LoteResponse.fromDomain(creado));
    }

    @PostMapping("/reservar")
    public ResponseEntity<ReservarStockResponse> reservar(@Valid @RequestBody ReservarStockRequest request) {
        ResultadoReserva resultado = reservarStock.reservarStock(new ReservarStockCommand(
                request.productoId(),
                request.cantidad(),
                request.canal()
        ));
        return ResponseEntity.ok(ReservarStockResponse.fromDomain(resultado));
    }

    @PostMapping("/escanear-caducidad")
    public ResponseEntity<ResumenEscaneoResponse> escanearCaducidad() {
        return ResponseEntity.ok(ResumenEscaneoResponse.fromDomain(
                escanearCaducidad.escanearLotesProximosAVencer()
        ));
    }

    private boolean esPersonalAutorizado(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_ADMIN")
                        || authority.equals("ROLE_JEFE")
                        || authority.equals("ROLE_EMPLEADO"));
    }
}
