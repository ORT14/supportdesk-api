package com.ort14.supportdesk.integration;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.ort14.supportdesk.user.Role;
import com.ort14.supportdesk.user.User;

class AuthIntegrationTest extends IntegrationTestBase {

    @Test
    void registerLoginAndGetProfile() throws Exception {
        mvc.perform(json(post("/api/auth/register"), null, """
                        {"email": "Laura@Example.com", "fullName": "Laura Pérez", "password": "%s"}
                        """.formatted(PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("laura@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        String token = login("LAURA@example.com");

        mvc.perform(auth(get("/api/users/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("laura@example.com"))
                .andExpect(jsonPath("$.fullName").value("Laura Pérez"));
    }

    @Test
    void registerCannotChooseRole() throws Exception {
        mvc.perform(json(post("/api/auth/register"), null, """
                        {"email": "intruso@example.com", "fullName": "Intruso", "password": "%s", "role": "ADMIN"}
                        """.formatted(PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        createUser("repetido@example.com", Role.CUSTOMER);

        mvc.perform(json(post("/api/auth/register"), null, """
                        {"email": "REPETIDO@example.com", "fullName": "Otro", "password": "%s"}
                        """.formatted(PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("repetido@example.com")));
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        mvc.perform(json(post("/api/auth/register"), null, """
                        {"email": "no-es-un-email", "fullName": "", "password": "corta"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Datos no válidos"))
                .andExpect(jsonPath("$.errors.email").value(containsString("correo electrónico")))
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void wrongPasswordReturnsUnauthorized() throws Exception {
        createUser("cliente@example.com", Role.CUSTOMER);

        mvc.perform(json(post("/api/auth/login"), null, """
                        {"email": "cliente@example.com", "password": "incorrecta"}
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsRequireToken() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/tickets"), "token-falso")).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAdminCanCreateStaffUsers() throws Exception {
        String customerToken = tokenFor("cliente@example.com", Role.CUSTOMER);
        String adminToken = tokenFor("admin@example.com", Role.ADMIN);
        String newAgent = """
                {"email": "agente@example.com", "fullName": "Agente Nuevo", "password": "%s", "role": "AGENT"}
                """.formatted(PASSWORD);

        mvc.perform(json(post("/api/users"), customerToken, newAgent))
                .andExpect(status().isForbidden());

        mvc.perform(json(post("/api/users"), adminToken, newAgent))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("AGENT"));

        mvc.perform(auth(get("/api/users").param("role", "AGENT"), adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("agente@example.com"));
    }

    @Test
    void deactivatedUserCannotLoginNorUseOldToken() throws Exception {
        String adminToken = tokenFor("admin@example.com", Role.ADMIN);
        User customer = createUser("cliente@example.com", Role.CUSTOMER);
        String customerToken = login("cliente@example.com");

        mvc.perform(json(patch("/api/users/{id}/status", customer.getId()), adminToken, """
                        {"active": false}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mvc.perform(auth(get("/api/users/me"), customerToken))
                .andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/auth/login"), null, """
                        {"email": "cliente@example.com", "password": "%s"}
                        """.formatted(PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCannotDeactivateThemselves() throws Exception {
        User admin = createUser("admin@example.com", Role.ADMIN);
        String adminToken = login("admin@example.com");

        mvc.perform(json(patch("/api/users/{id}/status", admin.getId()), adminToken, """
                        {"active": false}
                        """))
                .andExpect(status().isConflict());
    }
}
