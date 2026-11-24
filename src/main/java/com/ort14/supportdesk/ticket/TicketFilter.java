package com.ort14.supportdesk.ticket;

/**
 * Parámetros opcionales de búsqueda del listado de incidencias.
 *
 * @param status     filtra por estado
 * @param priority   filtra por prioridad
 * @param assigneeId filtra por agente asignado
 * @param unassigned si es true, solo las que no tienen agente asignado
 * @param q          texto a buscar en el título o la descripción
 */
public record TicketFilter(
        TicketStatus status,
        TicketPriority priority,
        Long assigneeId,
        Boolean unassigned,
        String q) {
}
