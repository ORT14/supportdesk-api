package com.ort14.supportdesk.ticket;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo de vida de una incidencia.
 *
 * <pre>
 * OPEN ──► IN_PROGRESS ──► RESOLVED ──► CLOSED
 *   │           │              │
 *   │           ▼              └──► IN_PROGRESS (reapertura)
 *   └──────► CANCELLED
 * </pre>
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    CANCELLED;

    public Set<TicketStatus> allowedTransitions() {
        return switch (this) {
            case OPEN -> EnumSet.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS -> EnumSet.of(RESOLVED, CANCELLED);
            case RESOLVED -> EnumSet.of(CLOSED, IN_PROGRESS);
            case CLOSED, CANCELLED -> EnumSet.noneOf(TicketStatus.class);
        };
    }

    public boolean canTransitionTo(TicketStatus target) {
        return allowedTransitions().contains(target);
    }

    public boolean isFinal() {
        return allowedTransitions().isEmpty();
    }
}
