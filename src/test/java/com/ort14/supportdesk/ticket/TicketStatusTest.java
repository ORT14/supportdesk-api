package com.ort14.supportdesk.ticket;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TicketStatusTest {

    @ParameterizedTest(name = "{0} -> {1} = {2}")
    @CsvSource({
            "OPEN, IN_PROGRESS, true",
            "OPEN, CANCELLED, true",
            "OPEN, RESOLVED, false",
            "OPEN, CLOSED, false",
            "IN_PROGRESS, RESOLVED, true",
            "IN_PROGRESS, CANCELLED, true",
            "IN_PROGRESS, OPEN, false",
            "RESOLVED, CLOSED, true",
            "RESOLVED, IN_PROGRESS, true",
            "RESOLVED, CANCELLED, false",
            "CLOSED, IN_PROGRESS, false",
            "CANCELLED, OPEN, false"
    })
    void validatesTransitions(TicketStatus from, TicketStatus to, boolean expected) {
        assertThat(from.canTransitionTo(to)).isEqualTo(expected);
    }

    @Test
    void onlyClosedAndCancelledAreFinal() {
        assertThat(TicketStatus.CLOSED.isFinal()).isTrue();
        assertThat(TicketStatus.CANCELLED.isFinal()).isTrue();
        assertThat(TicketStatus.OPEN.isFinal()).isFalse();
        assertThat(TicketStatus.IN_PROGRESS.isFinal()).isFalse();
        assertThat(TicketStatus.RESOLVED.isFinal()).isFalse();
    }
}
