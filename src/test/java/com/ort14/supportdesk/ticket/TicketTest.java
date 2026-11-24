package com.ort14.supportdesk.ticket;

import static com.ort14.supportdesk.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.ort14.supportdesk.common.BusinessRuleException;
import com.ort14.supportdesk.user.Role;
import com.ort14.supportdesk.user.User;

class TicketTest {

    private final User customer = user(1, Role.CUSTOMER);
    private final User agent = user(2, Role.AGENT);

    private Ticket newTicket() {
        return new Ticket("Error al iniciar sesión", "Descripción", TicketPriority.MEDIUM, customer);
    }

    @Test
    void newTicketIsOpenAndUnassigned() {
        Ticket ticket = newTicket();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getAssignee()).isNull();
        assertThat(ticket.isRequestedBy(customer)).isTrue();
        assertThat(ticket.isRequestedBy(agent)).isFalse();
    }

    @Test
    void cannotStartWorkWithoutAssignee() {
        Ticket ticket = newTicket();
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.IN_PROGRESS))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("asignada");
    }

    @Test
    void resolvingSetsResolvedAtAndReopeningClearsIt() {
        Ticket ticket = newTicket();
        ticket.assignTo(agent);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.changeStatus(TicketStatus.RESOLVED);
        assertThat(ticket.getResolvedAt()).isNotNull();

        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getResolvedAt()).isNull();
    }

    @Test
    void rejectsInvalidTransition() {
        Ticket ticket = newTicket();
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.CLOSED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("OPEN a CLOSED");
    }

    @Test
    void cannotAssignToCustomer() {
        Ticket ticket = newTicket();
        assertThatThrownBy(() -> ticket.assignTo(user(3, Role.CUSTOMER)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotAssignToInactiveAgent() {
        Ticket ticket = newTicket();
        User inactive = user(4, Role.AGENT);
        inactive.setActive(false);
        assertThatThrownBy(() -> ticket.assignTo(inactive))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void closedTicketDoesNotAcceptChanges() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.CANCELLED);
        assertThatThrownBy(() -> ticket.changePriority(TicketPriority.HIGH))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> ticket.assignTo(agent))
                .isInstanceOf(BusinessRuleException.class);
    }
}
