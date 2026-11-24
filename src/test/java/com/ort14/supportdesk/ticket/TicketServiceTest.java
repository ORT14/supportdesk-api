package com.ort14.supportdesk.ticket;

import static com.ort14.supportdesk.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

import com.ort14.supportdesk.common.BadRequestException;
import com.ort14.supportdesk.common.ResourceNotFoundException;
import com.ort14.supportdesk.ticket.TicketDtos.CreateTicketRequest;
import com.ort14.supportdesk.ticket.TicketDtos.TicketResponse;
import com.ort14.supportdesk.user.Role;
import com.ort14.supportdesk.user.User;
import com.ort14.supportdesk.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository tickets;

    @Mock
    private UserRepository users;

    @InjectMocks
    private TicketService service;

    private final User customer = user(1, Role.CUSTOMER);
    private final User otherCustomer = user(2, Role.CUSTOMER);
    private final User agent = user(3, Role.AGENT);

    private Ticket existingTicket() {
        return new Ticket("Error al iniciar sesión", "Descripción", TicketPriority.MEDIUM, customer);
    }

    @Test
    void createUsesMediumPriorityByDefaultAndTrimsText() {
        when(users.getReferenceById(1L)).thenReturn(customer);
        when(tickets.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse response = service.create(
                new CreateTicketRequest("  Error al pagar  ", "  No funciona  ", null), customer);

        assertThat(response.priority()).isEqualTo(TicketPriority.MEDIUM);
        assertThat(response.title()).isEqualTo("Error al pagar");
        assertThat(response.description()).isEqualTo("No funciona");
        assertThat(response.status()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void customerCannotSeeSomeoneElsesTicket() {
        when(tickets.findWithUsersById(10L)).thenReturn(Optional.of(existingTicket()));

        assertThatThrownBy(() -> service.get(10L, otherCustomer))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void agentCanSeeAnyTicket() {
        when(tickets.findWithUsersById(10L)).thenReturn(Optional.of(existingTicket()));

        assertThat(service.get(10L, agent).title()).isEqualTo("Error al iniciar sesión");
    }

    @Test
    void agentStartingWorkOnUnassignedTicketTakesIt() {
        when(tickets.findWithUsersById(10L)).thenReturn(Optional.of(existingTicket()));
        when(users.getReferenceById(3L)).thenReturn(agent);

        TicketResponse response = service.changeStatus(10L, TicketStatus.IN_PROGRESS, agent);

        assertThat(response.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(response.assignee().id()).isEqualTo(3L);
    }

    @Test
    void customerCanCancelOwnOpenTicket() {
        when(tickets.findWithUsersById(10L)).thenReturn(Optional.of(existingTicket()));

        assertThat(service.changeStatus(10L, TicketStatus.CANCELLED, customer).status())
                .isEqualTo(TicketStatus.CANCELLED);
    }

    @Test
    void customerCannotResolveTicket() {
        Ticket ticket = existingTicket();
        ticket.assignTo(agent);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        when(tickets.findWithUsersById(10L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> service.changeStatus(10L, TicketStatus.RESOLVED, customer))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void customerCannotAssignOrChangePriority() {
        assertThatThrownBy(() -> service.assign(10L, 3L, customer))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.changePriority(10L, TicketPriority.URGENT, customer))
                .isInstanceOf(AccessDeniedException.class);
        verify(tickets, never()).findWithUsersById(any());
    }

    @Test
    void assignFailsWhenAssigneeDoesNotExist() {
        when(tickets.findWithUsersById(10L)).thenReturn(Optional.of(existingTicket()));
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assign(10L, 99L, agent))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Usuario");
    }

    @Test
    void rejectsSortingByNonWhitelistedField() {
        PageRequest pageable = PageRequest.of(0, 20, Sort.by("requester.passwordHash"));

        assertThatThrownBy(() -> service.search(new TicketFilter(null, null, null, null, null), pageable, agent))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void statsIncludesEveryStatus() {
        when(tickets.countByStatus()).thenReturn(List.of(statusCount(TicketStatus.OPEN, 4)));

        var stats = service.stats(agent);

        assertThat(stats.total()).isEqualTo(4);
        assertThat(stats.byStatus()).hasSize(TicketStatus.values().length)
                .containsEntry(TicketStatus.OPEN, 4L)
                .containsEntry(TicketStatus.CLOSED, 0L);
    }

    private static TicketRepository.StatusCount statusCount(TicketStatus status, long total) {
        return new TicketRepository.StatusCount() {
            @Override
            public TicketStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }
}
