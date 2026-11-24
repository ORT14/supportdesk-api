package com.ort14.supportdesk.ticket;

import java.time.Instant;
import java.util.Map;

import com.ort14.supportdesk.user.UserDtos.UserSummary;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class TicketDtos {

    private TicketDtos() {
    }

    public record CreateTicketRequest(
            @NotBlank @Size(min = 5, max = 120) String title,
            @NotBlank @Size(max = 5000) String description,
            TicketPriority priority) {
    }

    public record ChangeStatusRequest(@NotNull TicketStatus status) {
    }

    public record ChangePriorityRequest(@NotNull TicketPriority priority) {
    }

    public record AssignTicketRequest(@NotNull Long assigneeId) {
    }

    public record TicketResponse(
            Long id,
            String title,
            String description,
            TicketStatus status,
            TicketPriority priority,
            UserSummary requester,
            UserSummary assignee,
            Instant createdAt,
            Instant updatedAt,
            Instant resolvedAt) {

        public static TicketResponse from(Ticket ticket) {
            return new TicketResponse(
                    ticket.getId(),
                    ticket.getTitle(),
                    ticket.getDescription(),
                    ticket.getStatus(),
                    ticket.getPriority(),
                    UserSummary.from(ticket.getRequester()),
                    UserSummary.from(ticket.getAssignee()),
                    ticket.getCreatedAt(),
                    ticket.getUpdatedAt(),
                    ticket.getResolvedAt());
        }
    }

    public record TicketStatsResponse(Map<TicketStatus, Long> byStatus, long total) {
    }
}
