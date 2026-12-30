package com.djharo.api.order.exception.custom;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String message) {
        super(message);
    }

    //Otro constructor util podria ser
    /*
    Capturar otro error previo (por ejemplo, un fallo de base de datos)
    y envolverlo en mi excepción sin perder el rastro original del error.
    */
    public ProductNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
