package com.ort14.supportdesk.ticket;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.ort14.supportdesk.user.User;

/**
 * Filtros dinámicos para el listado de incidencias.
 */
final class TicketSpecifications {

    private TicketSpecifications() {
    }

    static Specification<Ticket> forSearch(TicketFilter filter, User actor) {
        List<Specification<Ticket>> specs = new ArrayList<>();
        if (!actor.isStaff()) {
            // Un cliente solo ve sus propias incidencias, filtre lo que filtre.
            specs.add((root, query, cb) -> cb.equal(root.get("requester").get("id"), actor.getId()));
        }
        if (filter.status() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("status"), filter.status()));
        }
        if (filter.priority() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("priority"), filter.priority()));
        }
        if (filter.assigneeId() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("assignee").get("id"), filter.assigneeId()));
        }
        if (Boolean.TRUE.equals(filter.unassigned())) {
            specs.add((root, query, cb) -> cb.isNull(root.get("assignee")));
        }
        if (filter.q() != null && !filter.q().isBlank()) {
            String pattern = "%" + escapeLike(filter.q().trim().toLowerCase(Locale.ROOT)) + "%";
            specs.add((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), pattern, '\\'),
                    cb.like(cb.lower(root.get("description")), pattern, '\\')));
        }
        return Specification.allOf(specs);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
