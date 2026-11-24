package com.ort14.supportdesk.ticket;

import java.net.URI;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.ort14.supportdesk.auth.CurrentUserProvider;
import com.ort14.supportdesk.common.PageResponse;
import com.ort14.supportdesk.ticket.TicketDtos.AssignTicketRequest;
import com.ort14.supportdesk.ticket.TicketDtos.ChangePriorityRequest;
import com.ort14.supportdesk.ticket.TicketDtos.ChangeStatusRequest;
import com.ort14.supportdesk.ticket.TicketDtos.CreateTicketRequest;
import com.ort14.supportdesk.ticket.TicketDtos.TicketResponse;
import com.ort14.supportdesk.ticket.TicketDtos.TicketStatsResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Incidencias")
public class TicketController {

    private final TicketService ticketService;
    private final CurrentUserProvider currentUser;

    public TicketController(TicketService ticketService, CurrentUserProvider currentUser) {
        this.ticketService = ticketService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @Operation(summary = "Abre una incidencia nueva")
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody CreateTicketRequest request) {
        TicketResponse created = ticketService.create(request, currentUser.get());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lista incidencias con filtros y paginación",
            description = "Los clientes solo ven sus incidencias. "
                    + "Ordenable por createdAt, updatedAt, resolvedAt, status, title o id.")
    public PageResponse<TicketResponse> search(
            @ParameterObject TicketFilter filter,
            @ParameterObject
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(ticketService.search(filter, pageable, currentUser.get()));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    @Operation(summary = "Número de incidencias por estado")
    public TicketStatsResponse stats() {
        return ticketService.stats(currentUser.get());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una incidencia")
    public TicketResponse get(@PathVariable Long id) {
        return ticketService.get(id, currentUser.get());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cambia el estado de una incidencia",
            description = "Agentes: cualquier transición válida. Clientes: cancelar si está OPEN, "
                    + "cerrar o reabrir si está RESOLVED.")
    public TicketResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return ticketService.changeStatus(id, request.status(), currentUser.get());
    }

    @PutMapping("/{id}/assignee")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    @Operation(summary = "Asigna la incidencia a un agente")
    public TicketResponse assign(@PathVariable Long id, @Valid @RequestBody AssignTicketRequest request) {
        return ticketService.assign(id, request.assigneeId(), currentUser.get());
    }

    @PatchMapping("/{id}/priority")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    @Operation(summary = "Cambia la prioridad de una incidencia")
    public TicketResponse changePriority(@PathVariable Long id, @Valid @RequestBody ChangePriorityRequest request) {
        return ticketService.changePriority(id, request.priority(), currentUser.get());
    }
}
