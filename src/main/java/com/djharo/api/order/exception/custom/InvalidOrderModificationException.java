package com.djharo.api.order.exception.custom;

public class InvalidOrderModificationException extends RuntimeException {

    public InvalidOrderModificationException(String message) {
        super(message);
    }
}
