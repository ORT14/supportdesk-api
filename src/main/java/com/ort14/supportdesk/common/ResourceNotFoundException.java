package com.ort14.supportdesk.common;

/**
 * El recurso no existe o el usuario actual no tiene permiso para verlo.
 * En ambos casos se responde 404 para no revelar la existencia de recursos ajenos.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " con id " + id + " no encontrado");
    }
}
