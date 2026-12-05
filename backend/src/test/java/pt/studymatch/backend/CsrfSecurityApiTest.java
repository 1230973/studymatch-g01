
package pt.studymatch.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.model.UserAccount;
import pt.studymatch.backend.repository.UserAccountRepository;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@SpringBootTest(classes = StudyMatchApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CsrfSecurityApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String CONTEXT_JSON = """
            {
                "name": "Contexto teste CSRF",
                "description": "Teste de seguranca"
            }
            """;

    @Test
    void shouldProvideCsrfTokenBeforeLogin()
            throws Exception {

        mvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName")
                        .value("X-CSRF-TOKEN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(header().string(
                        "Cache-Control", "no-store"));
    }

    @Test
    @WithMockUser(
            username = "professor",
            roles = "TEACHER"
    )
    void shouldRejectMissingCsrfToken()
            throws Exception {

        mvc.perform(post("/api/grouping-contexts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTEXT_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(
            username = "professor",
            roles = "TEACHER"
    )
    void shouldRejectInvalidCsrfToken()
            throws Exception {

        mvc.perform(post("/api/grouping-contexts")
                        .with(csrf().useInvalidToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTEXT_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(
            username = "professor",
            roles = "TEACHER"
    )
    void shouldAcceptValidCsrfToken()
            throws Exception {

        mvc.perform(post("/api/grouping-contexts")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTEXT_JSON))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(
            username = "aluno",
            roles = "STUDENT"
    )
    void shouldRejectStudentEvenWithValidCsrfToken()
            throws Exception {

        mvc.perform(post("/api/grouping-contexts")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTEXT_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectLoginWithoutCsrfToken()
            throws Exception {

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "csrf-professor",
                                    "password": "csrf-test-password"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRotateSessionAndCsrfTokenAfterLogin()
            throws Exception {

        userAccounts.save(
                new UserAccount(
                        "csrf-professor",
                        passwordEncoder.encode(
                                "csrf-test-password"
                        ),
                        "ROLE_TEACHER",
                        null
                )
        );

        MvcResult csrfResult = mvc.perform(
                        get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) csrfResult.getRequest()
                        .getSession(false);

        assertNotNull(session);

        String oldSessionId = session.getId();

        JsonNode oldCsrf = objectMapper.readTree(
                csrfResult.getResponse()
                        .getContentAsString()
        );

        String headerName =
                oldCsrf.get("headerName").asText();

        String oldToken =
                oldCsrf.get("token").asText();

        MvcResult loginResult = mvc.perform(
                        post("/api/auth/login")
                                .session(session)
                                .header(headerName, oldToken)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "username": "csrf-professor",
                                            "password": "csrf-test-password"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession authenticatedSession =
                (MockHttpSession) loginResult.getRequest()
                        .getSession(false);

        assertNotNull(authenticatedSession);

        assertNotEquals(
                oldSessionId,
                authenticatedSession.getId()
        );

        mvc.perform(get("/api/auth/me")
                        .session(authenticatedSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username")
                        .value("csrf-professor"));

        MvcResult newCsrfResult = mvc.perform(
                        get("/api/auth/csrf")
                                .session(authenticatedSession))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode newCsrf = objectMapper.readTree(
                newCsrfResult.getResponse()
                        .getContentAsString()
        );

        String newToken =
                newCsrf.get("token").asText();

        // O token anterior ja nao pode ser utilizado.
        mvc.perform(post("/api/grouping-contexts")
                        .session(authenticatedSession)
                        .header(headerName, oldToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTEXT_JSON))
                .andExpect(status().isForbidden());

        // O novo token permite realizar a operacao.
        mvc.perform(post("/api/grouping-contexts")
                        .session(authenticatedSession)
                        .header(headerName, newToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTEXT_JSON))
                .andExpect(status().isCreated());

        // O logout tambem exige um token valido.
        mvc.perform(post("/api/auth/logout")
                        .session(authenticatedSession)
                        .header(headerName, newToken))
                .andExpect(status().isOk());
    }
}
