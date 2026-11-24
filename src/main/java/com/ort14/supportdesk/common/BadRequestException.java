package com.ort14.supportdesk.common;

/**
 * Parámetros de la petición no válidos que no detecta Bean Validation. Se traduce a 400.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
