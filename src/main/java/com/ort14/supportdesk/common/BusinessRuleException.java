package com.ort14.supportdesk.common;

/**
 * Operación válida en forma pero que choca con el estado actual del recurso
 * (por ejemplo, una transición de estado no permitida o un email ya registrado).
 * Se traduce a 409 Conflict.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
