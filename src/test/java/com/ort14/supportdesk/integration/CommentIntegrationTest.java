package com.ort14.supportdesk.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.ort14.supportdesk.user.Role;

class CommentIntegrationTest extends IntegrationTestBase {

    @Test
    void internalNotesAreHiddenFromCustomers() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        String agentToken = tokenFor("agente@example.com", Role.AGENT);
        long id = createTicket(customerToken, "No llegan los correos");

        mvc.perform(json(post("/api/tickets/{id}/comments", id), customerToken, """
                        {"body": "Sigue sin funcionar"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.internal").value(false))
                .andExpect(jsonPath("$.author.email").value("cliente@example.com"));
        mvc.perform(json(post("/api/tickets/{id}/comments", id), agentToken, """
                        {"body": "Revisar logs del servidor SMTP", "internal": true}
                        """))
                .andExpect(status().isCreated());

        mvc.perform(auth(get("/api/tickets/{id}/comments", id), customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].body").value("Sigue sin funcionar"));
        mvc.perform(auth(get("/api/tickets/{id}/comments", id), agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].internal").value(true));
    }

    @Test
    void customerCannotWriteInternalNotesNorCommentOthersTickets() throws Exception {
        String aliceToken = tokenFor("alice@example.com", Role.CUSTOMER);
        String bobToken = tokenFor("bob@example.com", Role.CUSTOMER);
        long id = createTicket(aliceToken, "Incidencia de Alice");

        mvc.perform(json(post("/api/tickets/{id}/comments", id), aliceToken, """
                        {"body": "Nota", "internal": true}
                        """))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/tickets/{id}/comments", id), bobToken, """
                        {"body": "Hola"}
                        """))
                .andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/tickets/{id}/comments", id), bobToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelledTicketDoesNotAcceptComments() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        long id = createTicket(customerToken, "Ya no hace falta");

        mvc.perform(json(patch("/api/tickets/{id}/status", id), customerToken, """
                        {"status": "CANCELLED"}
                        """))
                .andExpect(status().isOk());
        mvc.perform(json(post("/api/tickets/{id}/comments", id), customerToken, """
                        {"body": "Otro comentario"}
                        """))
                .andExpect(status().isConflict());
    }
}
