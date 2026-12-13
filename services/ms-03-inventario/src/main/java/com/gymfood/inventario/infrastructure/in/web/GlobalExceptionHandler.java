package com.gymfood.inventario.infrastructure.in.web;

import com.gymfood.inventario.domain.exception.ConcurrenciaInventarioException;
import com.gymfood.inventario.domain.exception.StockInsuficienteException;
import com.gymfood.inventario.infrastructure.in.web.dto.StockInsuficienteResponse;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(StockInsuficienteException.class)
    public ResponseEntity<StockInsuficienteResponse> handleStockInsuficiente(StockInsuficienteException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new StockInsuficienteResponse(
                        ex.getProductoId(),
                        ex.getStockFisico(),
                        ex.getStockWeb(),
                        ex.getMessage()
                ));
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, ConcurrenciaInventarioException.class})
    public ResponseEntity<Map<String, String>> handleConcurrencia(Exception ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of(
                        "error", "CONCURRENCIA_INVENTARIO",
                        "mensaje", "Conflicto de concurrencia al actualizar el inventario. Intente nuevamente."
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "error", "VALIDACION_INVALIDA",
                        "mensaje", detalle
                ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "error", "SOLICITUD_INVALIDA",
                        "mensaje", ex.getMessage()
                ));
    }
}
