
package pt.studymatch.backend;

import java.math.BigDecimal;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.model.AcademicRecord;
import pt.studymatch.backend.model.Competency;
import pt.studymatch.backend.model.CourseUnit;
import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.Student;

import pt.studymatch.backend.repository.AcademicRecordRepository;
import pt.studymatch.backend.repository.CompetencyRepository;
import pt.studymatch.backend.repository.CourseUnitRepository;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.StudentRepository;

import pt.studymatch.backend.service.StudentProfileService;

import static org.junit.jupiter.api.Assertions.*;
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
@WithMockUser(username = "professor", roles = "TEACHER")
class AcademicRecordUniquenessApiTest {

    private static final String STUDENT_NUMBER =
            "GRADETEST1";

    private static final String OTHER_STUDENT =
            "GRADETEST2";

    private static final String BASE_URL =
            "/api/students/" + STUDENT_NUMBER
            + "/academic-records";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentRepository students;

    @Autowired
    private DegreeCourseRepository courses;

    @Autowired
    private CourseUnitRepository courseUnits;

    @Autowired
    private CompetencyRepository competencies;

    @Autowired
    private AcademicRecordRepository academicRecords;

    @Autowired
    private StudentProfileService profileService;

    private Student student;
    private CourseUnit courseUnit;

    @BeforeEach
    void prepareData() {

        DegreeCourse course = courses.save(
                new DegreeCourse(
                        "GRADETEST",
                        "Engenharia Informatica",
                        180
                )
        );

        student = students.save(
                new Student(
                        STUDENT_NUMBER,
                        "Estudante de teste",
                        "gradetest1@example.org",
                        1,
                        course
                )
        );

        students.save(
                new Student(
                        OTHER_STUDENT,
                        "Outro estudante de teste",
                        "gradetest2@example.org",
                        1,
                        course
                )
        );

        Competency competency = competencies.save(
                new Competency(
                        "GRADETEST",
                        "Programacao de teste"
                )
        );

        courseUnit = new CourseUnit(
                "GRADETEST",
                "Programacao"
        );

        courseUnit.setCompetency(competency);

        courseUnit = courseUnits.save(courseUnit);
    }

    @Test
    void shouldRejectDuplicateGrade()
            throws Exception {

        createGrade(16, "2025/2026", 1);

        mvc.perform(createRequest(
                        16, "2025/2026", 1))
                .andExpect(status().isConflict());

        mvc.perform(createRequest(
                        18, "2025/2026", 2))
                .andExpect(status().isConflict());

        mvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].grade").value(16));
    }

    @Test
    void shouldReplaceGradeWithoutCreatingDuplicate()
            throws Exception {

        Long id = createGrade(16, "2025/2026", 1);

        mvc.perform(updateRequest(
                        BASE_URL, id, 18, 1, 16, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.grade").value(18));

        mvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].grade").value(18));

        var score = profileService
                .getStudentProfile(STUDENT_NUMBER)
                .competencies()
                .stream()
                .filter(c -> "GRADETEST".equals(c.code()))
                .findFirst()
                .orElseThrow();

        assertEquals(90.0, score.score(), 0.001);
        assertEquals(1, score.evidenceCount());
    }

    @Test
    void shouldAllowSameCourseUnitInDifferentYears()
            throws Exception {

        createGrade(16, "2025/2026", 1);
        createGrade(18, "2026/2027", 1);

        mvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void shouldRejectInvalidReplacementGrade()
            throws Exception {

        Long id = createGrade(16, "2025/2026", 1);

        mvc.perform(updateRequest(
                        BASE_URL, id, 21, 1, 16, 1))
                .andExpect(status().isBadRequest());

        mvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].grade").value(16));
    }

    @Test
    void shouldRejectRecordBelongingToAnotherStudent()
            throws Exception {

        Long id = createGrade(16, "2025/2026", 1);

        String otherUrl =
                "/api/students/" + OTHER_STUDENT
                + "/academic-records";

        mvc.perform(updateRequest(
                        otherUrl, id, 18, 1, 16, 1))
                .andExpect(status().isNotFound());

        mvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].grade").value(16));
    }

    @Test
    @WithMockUser(
            username = STUDENT_NUMBER,
            roles = "STUDENT"
    )
    void shouldPreventStudentFromChangingGrades()
            throws Exception {

        AcademicRecord record = academicRecords.save(
                new AcademicRecord(
                        student,
                        courseUnit,
                        new BigDecimal("16"),
                        "2025/2026",
                        1
                )
        );

        mvc.perform(updateRequest(
                        BASE_URL, record.getId(),
                        20, 1, 16, 1))
                .andExpect(status().isForbidden());

        assertEquals(
                0,
                new BigDecimal("16")
                        .compareTo(record.getGrade())
        );
    }

    @Test
    void shouldRejectReplacementIfGradeChangedMeanwhile()
            throws Exception {

        Long id = createGrade(16, "2025/2026", 1);

        mvc.perform(updateRequest(
                        BASE_URL, id, 18, 1, 16, 1))
                .andExpect(status().isOk());

        mvc.perform(updateRequest(
                        BASE_URL, id, 20, 1, 16, 1))
                .andExpect(status().isConflict());

        mvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].grade").value(18));
    }

    @Test
    void shouldEnforceDatabaseUniqueness() {

        academicRecords.saveAndFlush(
                new AcademicRecord(
                        student,
                        courseUnit,
                        new BigDecimal("16"),
                        "2025/2026",
                        1
                )
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> academicRecords.saveAndFlush(
                        new AcademicRecord(
                                student,
                                courseUnit,
                                new BigDecimal("18"),
                                "2025/2026",
                                2
                        )
                )
        );
    }

    private Long createGrade(
            int grade,
            String year,
            int semester) throws Exception {

        MvcResult result = mvc.perform(
                        createRequest(grade, year, semester))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString()
        ).get("id").asLong();
    }

    private MockHttpServletRequestBuilder createRequest(
            int grade,
            String year,
            int semester) {

        return post(BASE_URL)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "courseUnitCode": "GRADETEST",
                            "grade": %d,
                            "academicYear": "%s",
                            "semester": %d
                        }
                        """.formatted(grade, year, semester));
    }

    private MockHttpServletRequestBuilder updateRequest(
            String url,
            Long id,
            int grade,
            int semester,
            int expectedGrade,
            int expectedSemester) {

        return put(url + "/" + id)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "grade": %d,
                            "semester": %d,
                            "expectedGrade": %d,
                            "expectedSemester": %d
                        }
                        """.formatted(
                        grade,
                        semester,
                        expectedGrade,
                        expectedSemester
                ));
    }
}
