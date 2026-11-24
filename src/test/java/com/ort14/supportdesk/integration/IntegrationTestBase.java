package com.ort14.supportdesk.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.ort14.supportdesk.user.Role;
import com.ort14.supportdesk.user.User;
import com.ort14.supportdesk.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
abstract class IntegrationTestBase {

    protected static final String PASSWORD = "Password123!";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE ticket_comments, tickets, users RESTART IDENTITY CASCADE");
    }

    /** Crea un usuario directamente en BD (para agentes y administradores). */
    protected User createUser(String email, Role role) {
        return users.save(new User(email, "Usuario " + role, passwordEncoder.encode(PASSWORD), role));
    }

    protected String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    protected String tokenFor(String email, Role role) throws Exception {
        createUser(email, role);
        return login(email);
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String token,
            String content) {
        MockHttpServletRequestBuilder builder = request.contentType(MediaType.APPLICATION_JSON).content(content);
        return token == null ? builder : builder.header("Authorization", "Bearer " + token);
    }

    protected static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    protected long createTicket(String token, String title) throws Exception {
        String body = mvc.perform(json(post("/api/tickets"), token, """
                        {"title": "%s", "description": "Descripción de la incidencia"}
                        """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
