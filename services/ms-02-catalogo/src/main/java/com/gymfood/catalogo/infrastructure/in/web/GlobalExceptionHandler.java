package com.gymfood.catalogo.infrastructure.in.web;

import com.gymfood.catalogo.domain.exception.ArchivoInvalidoException;
import com.gymfood.catalogo.domain.exception.DescuentoNoAutorizadoException;
import com.gymfood.catalogo.domain.exception.LiquidacionNoAutorizadaException;
import com.gymfood.catalogo.domain.exception.MargenNegativoException;
import com.gymfood.catalogo.domain.exception.ProductoDuplicadoException;
import com.gymfood.catalogo.domain.exception.ProductoNotFoundException;
import com.gymfood.catalogo.domain.exception.ValidacionNegocioException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manejador global de excepciones REST que traduce errores de dominio a códigos HTTP exactos.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MargenNegativoException.class)
    public ResponseEntity<Map<String, Object>> handleMargenNegativo(MargenNegativoException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", ex.getErrorCode());
        body.put("mensaje", ex.getMessage());
        body.put("costoAdquisicion", ex.getCostoAdquisicion());
        body.put("precioPropuesto", ex.getPrecioPropuesto());
        body.put("perdidaProyectada", ex.getPerdidaProyectada());
        return ResponseEntity.status(422).body(body);
    }

    @ExceptionHandler({
            LiquidacionNoAutorizadaException.class,
            DescuentoNoAutorizadoException.class,
            AccessDeniedException.class
    })
    public ResponseEntity<Map<String, Object>> handleForbidden(RuntimeException ex) {
        String errorCode = switch (ex) {
            case LiquidacionNoAutorizadaException e -> e.getErrorCode();
            case DescuentoNoAutorizadoException e -> e.getErrorCode();
            default -> "ACCESO_DENEGADO";
        };
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", errorCode, "mensaje", ex.getMessage()));
    }

    @ExceptionHandler(ProductoNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ProductoNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getErrorCode(), "mensaje", ex.getMessage()));
    }

    @ExceptionHandler(ProductoDuplicadoException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ProductoDuplicadoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getErrorCode(), "mensaje", ex.getMessage()));
    }

    @ExceptionHandler({
            ArchivoInvalidoException.class,
            ValidacionNegocioException.class,
            MaxUploadSizeExceededException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<Map<String, Object>> handleBadRequest(Exception ex) {
        String code = ex instanceof ArchivoInvalidoException a ? a.getErrorCode() : "SOLICITUD_INVALIDA";
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", code, "mensaje", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String detalles = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "VALIDACION_CAMPOS", "mensaje", detalles));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex) {
        String detalles = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "VALIDACION_CAMPOS", "mensaje", detalles));
    }
}
