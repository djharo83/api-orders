package com.djharo.api.order.exception;

import com.djharo.api.order.exception.custom.InsufficientStockException;
import com.djharo.api.order.exception.custom.InvalidOrderModificationException;
import com.djharo.api.order.exception.custom.ProductNotFoundException;
import com.djharo.api.order.exception.custom.RemoteServiceUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // 1. Validaciones de Jakarta (@Valid en OrderDto: @NotNull, @Min, etc.)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationErrors(MethodArgumentNotValidException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Uno o más campos de la petición no son válidos"
        );
        problem.setTitle("Error de validación");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());

        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        problem.setProperty("errors", fieldErrors);

        return problem;
    }

    // 2. Excepción personalizada: Stock insuficiente (409 Conflict)
    @ExceptionHandler(InsufficientStockException.class)
    public ProblemDetail handleInsufficientStock(InsufficientStockException ex, HttpServletRequest request) {
        return buildProblemDetail(HttpStatus.CONFLICT, "Stock insuficiente", ex.getMessage(), request);
    }

    // 3. Excepción personalizada: Producto no encontrado (400 Bad Request en Orders)
    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException ex, HttpServletRequest request) {
        return buildProblemDetail(HttpStatus.BAD_REQUEST, "Producto inválido", ex.getMessage(), request);
    }

    // 4. Excepción personalizada: Intento de cambiar producto en PUT (400 Bad Request)
    @ExceptionHandler(InvalidOrderModificationException.class)
    public ProblemDetail handleInvalidOrderModification(InvalidOrderModificationException ex, HttpServletRequest request) {
        return buildProblemDetail(HttpStatus.BAD_REQUEST, "Modificación no permitida", ex.getMessage(), request);
    }

    // 5. Excepción personalizada: Microservicio de productos caído o inaccesible (503 Service Unavailable)
    @ExceptionHandler(RemoteServiceUnavailableException.class)
    public ProblemDetail handleRemoteServiceUnavailable(RemoteServiceUnavailableException ex, HttpServletRequest request) {
        return buildProblemDetail(HttpStatus.SERVICE_UNAVAILABLE, "Servicio externo no disponible", ex.getMessage(), request);
    }

    // 6. Compatibilidad con ResponseStatusException (502 Bad Gateway, 500 de compensación Saga, etc.)
    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleResponseStatusException(ResponseStatusException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getStatusCode(), ex.getReason());
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    // 7. Red de seguridad para cualquier error inesperado (500 Internal Server Error)
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex, HttpServletRequest request) {
        // 1. Para TI (en consola/logs): registras el error completo con su traza
        log.error("Error inesperado en la petición {} {}", request.getMethod(), request.getRequestURI(), ex);

        // 2. Para el CLIENTE (en Swagger/JSON): devuelves un mensaje seguro sin detalles internos
        return buildProblemDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor",
                "Ha ocurrido un error inesperado al procesar la solicitud",
                request
        );
    }

    private ProblemDetail buildProblemDetail(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
