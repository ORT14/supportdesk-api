package com.ort14.supportdesk.user;

public enum Role {
    /** Cliente que abre incidencias y solo ve las suyas. */
    CUSTOMER,
    /** Agente de soporte que gestiona las incidencias. */
    AGENT,
    /** Administrador: gestiona usuarios y tiene los permisos de agente. */
    ADMIN;

    public boolean isStaff() {
        return this == AGENT || this == ADMIN;
    }
}
