
package pt.studymatch.backend;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.dto.GroupGenerationResponse;
import pt.studymatch.backend.dto.GroupMemberResponse;

import pt.studymatch.backend.model.ContextParticipant;
import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.GroupFormationContext;
import pt.studymatch.backend.model.Student;

import pt.studymatch.backend.repository.ContextParticipantRepository;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.GroupFormationContextRepository;
import pt.studymatch.backend.repository.StudentRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.security.test.context.support.WithMockUser;
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "professor", roles = "TEACHER")
class AutomaticGroupGenerationApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DegreeCourseRepository courses;

    @Autowired
    private StudentRepository students;

    @Autowired
    private GroupFormationContextRepository contexts;

    @Autowired
    private ContextParticipantRepository participants;

    private static final String REQUEST = """
            {
                "strategy": "BALANCED_COMPETENCIES"
            }
            """;

    @Test
    void shouldGenerateAndPersistGroups() throws Exception {

        Fixture fixture = createFixture(9);

        String response = mvc.perform(
                post(url(fixture.contextId())).with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.groups.length()").value(2))
                .andExpect(jsonPath("$.groups[0].members.length()")
                        .value(5))
                .andExpect(jsonPath("$.groups[1].members.length()")
                        .value(4))
                .andReturn()
                .getResponse()
                .getContentAsString();

        GroupGenerationResponse generation =
                objectMapper.readValue(
                        response,
                        GroupGenerationResponse.class
                );

        List<String> assigned = generation.groups()
                .stream()
                .flatMap(group -> group.members().stream())
                .map(GroupMemberResponse::studentNumber)
                .toList();

        assertEquals(9, assigned.size());

        assertEquals(
                9,
                new HashSet<>(assigned).size()
        );

        assertEquals(
                new HashSet<>(fixture.numbers()),
                new HashSet<>(assigned)
        );

        mvc.perform(get(
                url(fixture.contextId()) + "/" + generation.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(generation.id()))
                .andExpect(jsonPath("$.groups.length()").value(2));

        mvc.perform(get(url(fixture.contextId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldPreserveGenerationHistory() throws Exception {

        Fixture fixture = createFixture(4);

        String firstResponse = mvc.perform(
                post(url(fixture.contextId())).with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        GroupGenerationResponse first =
                objectMapper.readValue(
                        firstResponse,
                        GroupGenerationResponse.class
                );

        String secondResponse = mvc.perform(
                post(url(fixture.contextId())).with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        GroupGenerationResponse second =
                objectMapper.readValue(
                        secondResponse,
                        GroupGenerationResponse.class
                );

        assertNotEquals(first.id(), second.id());

        mvc.perform(get(url(fixture.contextId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mvc.perform(get(
                url(fixture.contextId()) + "/" + first.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groups[0].members.length()")
                        .value(4));
    }

    @Test
    void shouldRejectImpossibleDistribution() throws Exception {

        Fixture fixture = createFixture(6);

        mvc.perform(post(url(fixture.contextId())).with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST))
                .andExpect(status().isBadRequest());

        mvc.perform(get(url(fixture.contextId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectUnsupportedStrategy() throws Exception {

        Fixture fixture = createFixture(4);

        mvc.perform(post(url(fixture.contextId())).with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "strategy": "INVALID"
                        }
                        """))
                .andExpect(status().isBadRequest());

        mvc.perform(get(url(fixture.contextId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectMissingContext() throws Exception {

        mvc.perform(post(url(Long.MAX_VALUE)).with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST))
                .andExpect(status().isNotFound());
    }

    private String url(Long contextId) {

        return "/api/grouping-contexts/"
                + contextId
                + "/generations";
    }

    private Fixture createFixture(int amount) {

        DegreeCourse course = courses.save(
                new DegreeCourse(
                        "AUTOEI",
                        "Engenharia Informatica",
                        180
                )
        );

        GroupFormationContext context = contexts.save(
                new GroupFormationContext(
                        "Teste de geracao automatica",
                        "Teste de integracao da API",
                        "professor-teste"
                )
        );

        List<String> numbers = new ArrayList<>();

        for (int i = 1; i <= amount; i++) {

            String number = "AUTO" + i;

            Student student = students.save(
                    new Student(
                            number,
                            "Estudante " + i,
                            "auto" + i + "@example.org",
                            1,
                            course
                    )
            );

            participants.save(
                    new ContextParticipant(context, student)
            );

            numbers.add(number);
        }

        return new Fixture(context.getId(), numbers);
    }

    private record Fixture(
            Long contextId,
            List<String> numbers
    ) {
    }
}
