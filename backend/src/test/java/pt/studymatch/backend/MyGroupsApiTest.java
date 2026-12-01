
package pt.studymatch.backend;

import java.util.ArrayList;
import java.util.List;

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

import pt.studymatch.backend.model.ContextParticipant;
import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.GroupFormationContext;
import pt.studymatch.backend.model.Student;
import pt.studymatch.backend.model.UserAccount;

import pt.studymatch.backend.repository.ContextParticipantRepository;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.GroupFormationContextRepository;
import pt.studymatch.backend.repository.StudentRepository;
import pt.studymatch.backend.repository.UserAccountRepository;

import pt.studymatch.backend.service.GroupGenerationService;
import pt.studymatch.backend.service.PlannedGroup;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(classes = StudyMatchApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MyGroupsApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private DegreeCourseRepository courses;

    @Autowired
    private StudentRepository students;

    @Autowired
    private GroupFormationContextRepository contexts;

    @Autowired
    private ContextParticipantRepository participants;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private GroupGenerationService generationService;

    @Test
    void shouldReturnOnlyAuthenticatedStudentGroups()
            throws Exception {

        createFixture(true);

        MvcResult login = mvc.perform(
                post("/api/auth/login").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "grupo-aluno",
                                    "password": "teste-grupos-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) login.getRequest()
                        .getSession(false);

        assertNotNull(session);

        mvc.perform(get("/api/me/groups")
                        .session(session)
                        .param("studentNumber", "GROUPAPI5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].groupNumber").value(1))
                .andExpect(jsonPath("$[0].members.length()").value(4))
                .andExpect(jsonPath(
                        "$[0].members[*].studentNumber",
                        hasItems(
                                "GROUPAPI1",
                                "GROUPAPI2",
                                "GROUPAPI3",
                                "GROUPAPI4"
                        )))
                .andExpect(jsonPath(
                        "$[0].members[*].studentNumber",
                        not(hasItems("GROUPAPI5"))
                ));
    }

    @Test
    @WithMockUser(
            username = "grupo-aluno",
            roles = "STUDENT"
    )
    void shouldReturnEmptyListWithoutAssignments()
            throws Exception {

        createFixture(false);

        mvc.perform(get("/api/me/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectUnauthenticatedUser()
            throws Exception {

        mvc.perform(get("/api/me/groups"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(
            username = "professor",
            roles = "TEACHER"
    )
    void shouldRejectTeacherFromStudentEndpoint()
            throws Exception {

        mvc.perform(get("/api/me/groups"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(
            username = "conta-inexistente",
            roles = "STUDENT"
    )
    void shouldRejectInvalidStudentAccount()
            throws Exception {

        mvc.perform(get("/api/me/groups"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(
            username = "grupo-aluno",
            roles = "STUDENT"
    )
    void shouldPreventStudentFromManagingGroups()
            throws Exception {

        Long contextId = createFixture(false);

        String baseUrl =
                "/api/grouping-contexts/" + contextId;

        mvc.perform(get("/api/grouping-contexts"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/grouping-contexts").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Contexto indevido"
                                }
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(put(baseUrl + "/participants").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "studentNumbers": ["GROUPAPI1"]
                                }
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(post(baseUrl + "/generations").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "strategy": "BALANCED_COMPETENCIES"
                                }
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(get(baseUrl + "/generations"))
                .andExpect(status().isForbidden());
    }

    private Long createFixture(boolean generate) {

        DegreeCourse course = courses.save(
                new DegreeCourse(
                        "GROUPAPI",
                        "Engenharia Informatica",
                        180
                )
        );

        GroupFormationContext context = contexts.save(
                new GroupFormationContext(
                        "Contexto de grupos",
                        "Teste de autorizacao",
                        "professor"
                )
        );

        List<String> numbers = new ArrayList<>();

        for (int i = 1; i <= 8; i++) {

            String number = "GROUPAPI" + i;

            Student student = students.save(
                    new Student(
                            number,
                            "Estudante " + i,
                            "groupapi" + i + "@example.org",
                            1,
                            course
                    )
            );

            participants.save(
                    new ContextParticipant(
                            context,
                            student
                    )
            );

            numbers.add(number);

            if (i == 1) {

                userAccounts.save(
                        new UserAccount(
                                "grupo-aluno",
                                passwordEncoder.encode(
                                        "teste-grupos-123"
                                ),
                                "ROLE_STUDENT",
                                student
                        )
                );
            }
        }

        if (generate) {

            generationService.saveFromMatching(
                    context.getId(),
                    List.of(
                            new PlannedGroup(
                                    numbers.subList(0, 4),
                                    80.0,
                                    "Primeiro grupo"
                            ),
                            new PlannedGroup(
                                    numbers.subList(4, 8),
                                    90.0,
                                    "Segundo grupo"
                            )
                    ),
                    "1.0",
                    "BALANCED_COMPETENCIES",
                    null
            );
        }

        return context.getId();
    }
}
