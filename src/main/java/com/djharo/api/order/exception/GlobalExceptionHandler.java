package com.djharo.api.order.exception;

import com.djharo.api.order.exception.custom.InsufficientStockException;
import com.djharo.api.order.exception.custom.InvalidOrderModificationException;
import com.djharo.api.order.exception.custom.ProductNotFoundException;
import com.djharo.api.order.exception.custom.RemoteServiceUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /*
    *
    Lo que se consigue con esta clase:

    • 100% homogénea: Todos los errores de mi API —tanto los ~15 internos de Spring MVC (404, 405, 415, @Valid, JSON inválido) como tus excepciones de negocio (400, 409, 503) y los fallos inesperados (500)— devuelven exactamente la misma estructura ProblemDetail con status, title, detail, instance y timestamp.
    *
    * */

    // 1. Punto común de salida para TODOS los errores de ResponseEntityExceptionHandler (los 2 sobrescritos + los ~13 del padre)
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request) {

        if (body instanceof ProblemDetail problem) {
            problem.setProperty("timestamp", Instant.now());
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    // 2. Validaciones de Jakarta (@Valid en OrderDto: @NotNull, @Min, etc.)
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Uno o más campos de la petición no son válidos"
        );
        problem.setTitle("Error de validación");

        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        problem.setProperty("errors", fieldErrors);

        return createResponseEntity(problem, headers, HttpStatus.BAD_REQUEST, request);
    }

    // 3. Error de lectura JSON (Enums inválidos, tipos erróneos o JSON mal formado)
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        String detail = "El cuerpo de la petición (JSON) está mal formado o contiene valores inválidos";

        Throwable cause = ex.getMostSpecificCause();
        if (cause != null && cause.getMessage() != null) {
            String causeMsg = cause.getMessage();
            if (causeMsg.contains("not one of the values accepted for Enum class")) {
                int start = causeMsg.indexOf('[');
                int end = causeMsg.indexOf(']');
                String validValues = (start != -1 && end != -1) ? causeMsg.substring(start, end + 1) : "";
                detail = "Valor no válido para el estado del pedido. Valores permitidos: " + validValues;
            }
        }

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setTitle("Error de lectura del JSON");

        return createResponseEntity(problem, headers, HttpStatus.BAD_REQUEST, request);
    }

    // 4. Excepciones personalizadas de negocio
    @ExceptionHandler(InsufficientStockException.class)
    public ProblemDetail handleInsufficientStock(InsufficientStockException ex, HttpServletRequest request) {
        return buildProblemDetail(HttpStatus.CONFLICT, "Stock insuficiente", ex.getMessage(), request);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException ex, HttpServletRequest request) {
        return buildProblemDetail(HttpStatus.BAD_REQUEST, "Producto inválido", ex.getMessage(), request);
    }

    @ExceptionHandler(InvalidOrderModificationException.class)
    public ProblemDetail handleInvalidOrderModification(InvalidOrderModificationException ex, HttpServletRequest request) {
        return buildProblemDetail(HttpStatus.BAD_REQUEST, "Modificación no permitida", ex.getMessage(), request);
    }

    @ExceptionHandler(RemoteServiceUnavailableException.class)
    public ProblemDetail handleRemoteServiceUnavailable(RemoteServiceUnavailableException ex, HttpServletRequest request) {
        log.error("Fallo de comunicación con servicio externo: {}", ex.getMessage(), ex);
        return buildProblemDetail(HttpStatus.SERVICE_UNAVAILABLE, "Servicio externo no disponible", ex.getMessage(), request);
    }

    // 5. Compatibilidad con ResponseStatusException (502 Bad Gateway, 500 de compensación Saga, etc.)
    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleResponseStatusException(ResponseStatusException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getStatusCode(), ex.getReason());
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    // 6. Red de seguridad final para errores inesperados (500 Internal Server Error)
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex, HttpServletRequest request) {
        log.error("Error inesperado en la petición {} {}", request.getMethod(), request.getRequestURI(), ex);
        return buildProblemDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor",
                "Ha ocurrido un error inesperado al procesar la solicitud",
                request
        );
    }

    // Método auxiliar para nuestras excepciones personalizadas
    private ProblemDetail buildProblemDetail(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
