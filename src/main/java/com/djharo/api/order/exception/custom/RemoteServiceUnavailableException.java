package com.djharo.api.order.exception.custom;

import lombok.experimental.StandardException;
import org.springframework.web.client.ResourceAccessException;

@StandardException//genera automáticamente los 4 constructores estándar de Java para excepciones
public class RemoteServiceUnavailableException extends RuntimeException {

//    public RemoteServiceUnavailableException(String message) {
//        super(message);
//    }
//
//    public RemoteServiceUnavailableException(String message, Throwable cause) {
//        super(message, cause);
//    }
}
/*La variable cause no está pensada para mostrarse en la respuesta JSON al cliente (en ProblemDetail), sino para conservar la cadena completa del error interno en los logs de tu servidor.

¿Qué pasa exactamente cuando llamas a super(message, cause)?

1. super(message, cause) guarda dentro del objeto RemoteServiceUnavailableException la excepción original (ResourceAccessException), conectando ambas como los eslabones de una cadena (Exception Chaining).
2. Si dentro de handleRemoteServiceUnavailable añades un log (por ejemplo, log.error("Fallo al conectar con el servicio remoto", ex);), Java imprimirá en la consola de IntelliJ ambos errores seguidos:text
com.djharo.api.order.exception.custom.RemoteServiceUnavailableException: El servicio de productos no está disponible
    at com.djharo.api.order.rest.impl.ProductRestImpl.getProductById(ProductRestImpl.java:64)
    ...
Caused by: org.springframework.web.client.ResourceAccessException: I/O error on GET request for "http://localhost:8080/products/10"
    ...
Caused by: java.net.ConnectException: Connection refused
Usa el código con precaución.
3. ¿Qué pasaría si NO pasaras cause? En tu consola solo verías "El servicio de productos no está disponible", pero perderías el motivo real (Connection refused porque el microservicio estaba apagado, SocketTimeoutException porque tardó demasiado, o UnknownHostException porque la URL estaba mal escrita).
(De hecho, es muy buena práctica añadir log.error("Fallo de comunicación con servicio externo: {}", ex.getMessage(), ex); dentro de handleRemoteServiceUnavailable para que esa traza con Caused by: quede registrada automáticamente cada vez que el microservicio de productos caiga).*/