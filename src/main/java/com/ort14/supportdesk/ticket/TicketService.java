package com.ort14.supportdesk.ticket;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ort14.supportdesk.common.BadRequestException;
import com.ort14.supportdesk.common.ResourceNotFoundException;
import com.ort14.supportdesk.ticket.TicketDtos.CreateTicketRequest;
import com.ort14.supportdesk.ticket.TicketDtos.TicketResponse;
import com.ort14.supportdesk.ticket.TicketDtos.TicketStatsResponse;
import com.ort14.supportdesk.user.User;
import com.ort14.supportdesk.user.UserRepository;

@Service
@Transactional
public class TicketService {

    /** Campos por los que se puede ordenar el listado (evita ordenar por campos internos). */
    static final Set<String> SORTABLE_FIELDS = new LinkedHashSet<>(
            List.of("createdAt", "updatedAt", "resolvedAt", "status", "title", "id"));

    private final TicketRepository tickets;
    private final UserRepository users;

    public TicketService(TicketRepository tickets, UserRepository users) {
        this.tickets = tickets;
        this.users = users;
    }

    public TicketResponse create(CreateTicketRequest request, User actor) {
        TicketPriority priority = request.priority() != null ? request.priority() : TicketPriority.MEDIUM;
        Ticket ticket = new Ticket(request.title().trim(), request.description().trim(), priority,
                users.getReferenceById(actor.getId()));
        return TicketResponse.from(tickets.save(ticket));
    }

    @Transactional(readOnly = true)
    public Page<TicketResponse> search(TicketFilter filter, Pageable pageable, User actor) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new BadRequestException("No se puede ordenar por '" + order.getProperty()
                        + "'. Campos permitidos: " + String.join(", ", SORTABLE_FIELDS));
            }
        }
        return tickets.findAll(TicketSpecifications.forSearch(filter, actor), pageable)
                .map(TicketResponse::from);
    }

    @Transactional(readOnly = true)
    public TicketResponse get(Long id, User actor) {
        return TicketResponse.from(requireVisible(id, actor));
    }

    public TicketResponse changeStatus(Long id, TicketStatus target, User actor) {
        Ticket ticket = requireVisible(id, actor);
        if (actor.isStaff()) {
            if (target == TicketStatus.IN_PROGRESS && ticket.getAssignee() == null) {
                // El agente que empieza a trabajar en una incidencia sin asignar se la queda.
                ticket.assignTo(users.getReferenceById(actor.getId()));
            }
        } else {
            checkCustomerCanMoveTo(ticket, target);
        }
        ticket.changeStatus(target);
        return TicketResponse.from(ticket);
    }

    public TicketResponse assign(Long id, Long assigneeId, User actor) {
        requireStaff(actor);
        Ticket ticket = requireVisible(id, actor);
        User assignee = users.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", assigneeId));
        ticket.assignTo(assignee);
        return TicketResponse.from(ticket);
    }

    public TicketResponse changePriority(Long id, TicketPriority priority, User actor) {
        requireStaff(actor);
        Ticket ticket = requireVisible(id, actor);
        ticket.changePriority(priority);
        return TicketResponse.from(ticket);
    }

    @Transactional(readOnly = true)
    public TicketStatsResponse stats(User actor) {
        requireStaff(actor);
        Map<TicketStatus, Long> byStatus = new EnumMap<>(TicketStatus.class);
        for (TicketStatus status : TicketStatus.values()) {
            byStatus.put(status, 0L);
        }
        for (TicketRepository.StatusCount count : tickets.countByStatus()) {
            byStatus.put(count.getStatus(), count.getTotal());
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        return new TicketStatsResponse(byStatus, total);
    }

    /**
     * Devuelve la incidencia si el usuario puede verla. Para un cliente, una incidencia ajena
     * se trata como inexistente (404) para no revelar qué identificadores existen.
     */
    @Transactional(readOnly = true)
    public Ticket requireVisible(Long id, User actor) {
        Ticket ticket = tickets.findWithUsersById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incidencia", id));
        if (!actor.isStaff() && !ticket.isRequestedBy(actor)) {
            throw new ResourceNotFoundException("Incidencia", id);
        }
        return ticket;
    }

    private static void checkCustomerCanMoveTo(Ticket ticket, TicketStatus target) {
        boolean allowed = switch (target) {
            case CANCELLED -> ticket.getStatus() == TicketStatus.OPEN;
            case CLOSED -> true;
            case IN_PROGRESS -> ticket.getStatus() == TicketStatus.RESOLVED;
            default -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException(
                    "Como cliente solo puedes cancelar una incidencia abierta o cerrar o reabrir una resuelta");
        }
    }

    private static void requireStaff(User actor) {
        if (!actor.isStaff()) {
            throw new AccessDeniedException("Solo el equipo de soporte puede realizar esta operación");
        }
    }
}
