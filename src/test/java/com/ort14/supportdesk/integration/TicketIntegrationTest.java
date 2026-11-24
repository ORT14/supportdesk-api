package com.ort14.supportdesk.integration;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.ort14.supportdesk.user.Role;
import com.ort14.supportdesk.user.User;

class TicketIntegrationTest extends IntegrationTestBase {

    @Test
    void fullLifecycleFromOpenToClosed() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        User agent = createUser("agente@example.com", Role.AGENT);
        String agentToken = login("agente@example.com");

        String created = mvc.perform(json(post("/api/tickets"), customerToken, """
                        {"title": "No puedo descargar facturas", "description": "Da error 500", "priority": "HIGH"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/tickets/1")))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.requester.email").value("cliente@example.com"))
                .andExpect(jsonPath("$.assignee").isEmpty())
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) com.jayway.jsonpath.JsonPath.read(created, "$.id")).longValue();

        mvc.perform(json(put("/api/tickets/{id}/assignee", id), agentToken, """
                        {"assigneeId": %d}
                        """.formatted(agent.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.id").value(agent.getId()));

        changeStatus(id, agentToken, "IN_PROGRESS").andExpect(status().isOk());
        changeStatus(id, agentToken, "RESOLVED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolvedAt").isNotEmpty());
        changeStatus(id, customerToken, "CLOSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        // Una incidencia cerrada ya no admite cambios.
        changeStatus(id, agentToken, "IN_PROGRESS").andExpect(status().isConflict());
    }

    @Test
    void customerOnlySeesOwnTickets() throws Exception {
        String aliceToken = tokenFor("alice@example.com", Role.CUSTOMER);
        String bobToken = tokenFor("bob@example.com", Role.CUSTOMER);
        String agentToken = tokenFor("agente@example.com", Role.AGENT);
        long aliceTicket = createTicket(aliceToken, "Incidencia de Alice");
        createTicket(bobToken, "Incidencia de Bob");

        mvc.perform(auth(get("/api/tickets"), aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Incidencia de Alice"));

        mvc.perform(auth(get("/api/tickets/{id}", aliceTicket), bobToken))
                .andExpect(status().isNotFound());

        mvc.perform(auth(get("/api/tickets"), agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void customerCannotResolveNorAssign() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        long id = createTicket(customerToken, "Problema con el correo");

        changeStatus(id, customerToken, "RESOLVED").andExpect(status().isForbidden());
        mvc.perform(json(put("/api/tickets/{id}/assignee", id), customerToken, """
                        {"assigneeId": 1}
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void agentStartingWorkAssignsTicketToThemselves() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        String agentToken = tokenFor("agente@example.com", Role.AGENT);
        long id = createTicket(customerToken, "Sin conexión a internet");

        changeStatus(id, agentToken, "IN_PROGRESS")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.email").value("agente@example.com"));
    }

    @Test
    void invalidTransitionReturnsConflict() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        String agentToken = tokenFor("agente@example.com", Role.AGENT);
        long id = createTicket(customerToken, "Pantalla en blanco");

        changeStatus(id, agentToken, "CLOSED")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Operación no permitida"));
    }

    @Test
    void filtersSearchAndPagination() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        String agentToken = tokenFor("agente@example.com", Role.AGENT);
        long first = createTicket(customerToken, "Error en la factura");
        createTicket(customerToken, "Cambio de contraseña");
        createTicket(customerToken, "Factura duplicada");
        changeStatus(first, agentToken, "IN_PROGRESS").andExpect(status().isOk());

        mvc.perform(auth(get("/api/tickets").param("q", "FACTURA"), agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mvc.perform(auth(get("/api/tickets").param("status", "IN_PROGRESS"), agentToken))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(first));

        mvc.perform(auth(get("/api/tickets").param("unassigned", "true"), agentToken))
                .andExpect(jsonPath("$.totalElements").value(2));

        mvc.perform(auth(get("/api/tickets").param("size", "2").param("page", "1")
                        .param("sort", "createdAt,asc"), agentToken))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Factura duplicada"));

        // Los comodines de LIKE se buscan como texto literal.
        mvc.perform(auth(get("/api/tickets").param("q", "%"), agentToken))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void invalidParametersReturnBadRequest() throws Exception {
        String agentToken = tokenFor("agente@example.com", Role.AGENT);

        mvc.perform(auth(get("/api/tickets").param("sort", "requester.passwordHash"), agentToken))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/tickets").param("status", "NO_EXISTE"), agentToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").exists());
        mvc.perform(json(patch("/api/tickets/{id}/status", 1), agentToken, """
                        {"status": "NO_EXISTE"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Petición no válida"));
        mvc.perform(json(post("/api/tickets"), agentToken, """
                        {"title": "abc", "description": ""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists());
    }

    @Test
    void statsAreOnlyForStaff() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        String agentToken = tokenFor("agente@example.com", Role.AGENT);
        createTicket(customerToken, "Primera incidencia");
        createTicket(customerToken, "Segunda incidencia");

        mvc.perform(auth(get("/api/tickets/stats"), customerToken))
                .andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/tickets/stats"), agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.byStatus.OPEN").value(2))
                .andExpect(jsonPath("$.byStatus.CLOSED").value(0));
    }

    @Test
    void staffCanChangePriority() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        String agentToken = tokenFor("agente@example.com", Role.AGENT);
        long id = createTicket(customerToken, "Servidor caído");

        mvc.perform(json(patch("/api/tickets/{id}/priority", id), agentToken, """
                        {"priority": "URGENT"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("URGENT"));
        mvc.perform(json(patch("/api/tickets/{id}/priority", id), customerToken, """
                        {"priority": "LOW"}
                        """))
                .andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions changeStatus(long id, String token, String target)
            throws Exception {
        return mvc.perform(json(patch("/api/tickets/{id}/status", id), token, """
                {"status": "%s"}
                """.formatted(target)));
    }
}
