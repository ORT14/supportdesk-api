package com.ort14.supportdesk.ticket;

import java.time.Instant;

import com.ort14.supportdesk.common.BusinessRuleException;
import com.ort14.supportdesk.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Incidencia abierta por un usuario. Las reglas de negocio (transiciones de estado,
 * asignación) viven en la propia entidad para que no se puedan saltar desde fuera.
 */
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status = TicketStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TicketPriority priority;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false, updatable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    /** Bloqueo optimista: evita que dos agentes pisen los cambios del otro. */
    @Version
    private long version;

    protected Ticket() {
        // requerido por JPA
    }

    public Ticket(String title, String description, TicketPriority priority, User requester) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.requester = requester;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void changeStatus(TicketStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new BusinessRuleException("No se puede pasar una incidencia de " + status + " a " + target);
        }
        if (target == TicketStatus.IN_PROGRESS && assignee == null) {
            throw new BusinessRuleException("La incidencia debe estar asignada antes de pasar a IN_PROGRESS");
        }
        if (target == TicketStatus.RESOLVED) {
            resolvedAt = Instant.now();
        } else if (status == TicketStatus.RESOLVED && target == TicketStatus.IN_PROGRESS) {
            resolvedAt = null;
        }
        status = target;
    }

    public void assignTo(User agent) {
        ensureNotFinal();
        if (!agent.isStaff()) {
            throw new BusinessRuleException("Solo se puede asignar a agentes o administradores");
        }
        if (!agent.isActive()) {
            throw new BusinessRuleException("No se puede asignar a un usuario desactivado");
        }
        this.assignee = agent;
    }

    public void changePriority(TicketPriority priority) {
        ensureNotFinal();
        this.priority = priority;
    }

    public boolean isRequestedBy(User user) {
        return requester.getId().equals(user.getId());
    }

    public void ensureNotFinal() {
        if (status.isFinal()) {
            throw new BusinessRuleException("La incidencia está " + status + " y ya no admite cambios");
        }
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public User getRequester() {
        return requester;
    }

    public User getAssignee() {
        return assignee;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public long getVersion() {
        return version;
    }
}
