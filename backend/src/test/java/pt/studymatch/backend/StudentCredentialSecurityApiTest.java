
package pt.studymatch.backend;

import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.UserAccount;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.UserAccountRepository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentCredentialSecurityApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DegreeCourseRepository courses;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void prepareCourse() {
        courses.findByCodeIgnoreCase("CRED")
                .orElseGet(() -> courses.save(
                        new DegreeCourse(
                                "CRED",
                                "Curso de Teste",
                                180
                        )
                ));
    }

    @Test
    void generatesSecureCredentialAndStoresOnlyHash()
            throws Exception {

        String credential = createStudent("CRED01");

        assertNotNull(credential);
        assertTrue(credential.matches("[A-Za-z0-9_-]{32}"));

        UserAccount account = userAccounts
                .findByUsernameIgnoreCase("CRED01")
                .orElseThrow();

        assertFalse(
                credential.equals(account.getPasswordHash()));

        assertTrue(passwordEncoder.matches(
                credential,
                account.getPasswordHash()));

        assertTrue(account.isEnabled());

        assertTrue("ROLE_STUDENT".equals(account.getRole()));
    }

    @Test
    void generatesDifferentCredentialsForDifferentStudents()
            throws Exception {

        String first = createStudent("CRED01");
        String second = createStudent("CRED02");

        assertFalse(first.equals(second));

        UserAccount firstAccount = userAccounts
                .findByUsernameIgnoreCase("CRED01")
                .orElseThrow();

        UserAccount secondAccount = userAccounts
                .findByUsernameIgnoreCase("CRED02")
                .orElseThrow();

        assertTrue(passwordEncoder.matches(
                first,
                firstAccount.getPasswordHash()));

        assertTrue(passwordEncoder.matches(
                second,
                secondAccount.getPasswordHash()));

        assertFalse(passwordEncoder.matches(
                first,
                secondAccount.getPasswordHash()));
    }

    @Test
    void doesNotExposeCredentialsWhenReadingStudents()
            throws Exception {

        createStudent("CRED01");

        mvc.perform(get("/api/students/CRED01")
                        .with(user("professor").roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentNumber")
                        .value("CRED01"))
                .andExpect(jsonPath("$.initialPassword")
                        .doesNotExist())
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotExist());

        mvc.perform(get("/api/students")
                        .with(user("professor").roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].initialPassword")
                        .isEmpty())
                .andExpect(jsonPath("$[*].passwordHash")
                        .isEmpty());
    }

    @Test
    void studentCanLoginWithGeneratedCredential()
            throws Exception {

        String credential = createStudent("CRED01");

        String loginBody = objectMapper.writeValueAsString(
                Map.of(
                        "username", "CRED01",
                        "password", credential
                ));

        MvcResult result = mvc.perform(
                        post("/api/auth/login")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) result.getRequest()
                        .getSession(false);

        assertNotNull(session);

        mvc.perform(get("/api/auth/me")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username")
                        .value("CRED01"))
                .andExpect(jsonPath("$.role")
                        .value("ROLE_STUDENT"));
    }

    @Test
    void studentCannotCreateAnotherStudentAccount()
            throws Exception {

        mvc.perform(post("/api/students")
                        .with(user("CRED01").roles("STUDENT"))
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentBody("CRED02")))
                .andExpect(status().isForbidden());

        assertFalse(
                userAccounts.existsByUsernameIgnoreCase("CRED02"));
    }

    @Test
    void anonymousUserCannotCreateStudentAccount()
            throws Exception {

        mvc.perform(post("/api/students")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentBody("CRED01")))
                .andExpect(status().isUnauthorized());

        assertFalse(
                userAccounts.existsByUsernameIgnoreCase("CRED01"));
    }

    private String createStudent(String number)
            throws Exception {

        MvcResult result = mvc.perform(post("/api/students")
                        .with(user("professor").roles("TEACHER"))
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentBody(number)))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Cache-Control", "no-store"))
                .andExpect(jsonPath("$.studentNumber")
                        .value(number))
                .andExpect(jsonPath("$.initialPassword")
                        .isString())
                .andReturn();

        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("initialPassword")
                .asText();
    }

    private String studentBody(String number)
            throws Exception {

        return objectMapper.writeValueAsString(
                Map.of(
                        "studentNumber", number,
                        "name", "Estudante de Teste " + number,
                        "institutionalEmail", number + "@example.org",
                        "enrolledYear", 1,
                        "degreeCourseCode", "CRED"
                ));
    }
}
