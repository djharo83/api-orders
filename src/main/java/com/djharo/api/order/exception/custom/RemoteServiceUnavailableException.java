package com.djharo.api.order.exception.custom;

import lombok.experimental.StandardException;

@StandardException//genera automáticamente los 4 constructores estándar de Java para excepciones
public class RemoteServiceUnavailableException extends RuntimeException {

//    public RemoteServiceUnavailableException(String message) {
//        super(message);
//    }
//
//    public RemoteServiceUnavailableException(String message, ResourceAccessException e) {
//        super(message, e);
//    }
}
