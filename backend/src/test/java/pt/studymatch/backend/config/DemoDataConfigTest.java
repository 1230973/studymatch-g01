
package pt.studymatch.backend.config;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.StudyMatchApplication;
import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.Student;
import pt.studymatch.backend.model.UserAccount;
import pt.studymatch.backend.repository.CompetencyRepository;
import pt.studymatch.backend.repository.CourseUnitRepository;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.StudentRepository;
import pt.studymatch.backend.repository.UserAccountRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        classes = StudyMatchApplication.class,
        properties = {
            "spring.datasource.url=jdbc:h2:mem:studymatch_demo_config_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
        }
)
@ActiveProfiles("test")
@Transactional
class DemoDataConfigTest {

    private static final String TEACHER_VARIABLE =
            "STUDYMATCH_DEMO_TEACHER_PASSWORD";

    private static final String STUDENT1_VARIABLE =
            "STUDYMATCH_DEMO_STUDENT1_PASSWORD";

    private static final String STUDENT2_VARIABLE =
            "STUDYMATCH_DEMO_STUDENT2_PASSWORD";

    private static final String RESET_VARIABLE =
            "STUDYMATCH_DEMO_RESET_CREDENTIALS";

    @Autowired
    private DegreeCourseRepository courses;

    @Autowired
    private StudentRepository students;

    @Autowired
    private CourseUnitRepository courseUnits;

    @Autowired
    private CompetencyRepository competencies;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void createsDemoAccountsAndAcademicData()
            throws Exception {

        MockEnvironment environment = validEnvironment();

        runDemo(environment);

        UserAccount teacher = account("professor");
        UserAccount student1 = account("2026001");
        UserAccount student2 = account("2026002");

        assertEquals("ROLE_TEACHER", teacher.getRole());
        assertNull(teacher.getStudent());

        assertEquals("ROLE_STUDENT", student1.getRole());
        assertEquals("ROLE_STUDENT", student2.getRole());

        assertEquals(
                "2026001",
                student1.getStudent().getStudentNumber());

        assertEquals(
                "2026002",
                student2.getStudent().getStudentNumber());

        assertCredential(
                "professor",
                environment.getRequiredProperty(TEACHER_VARIABLE));

        assertCredential(
                "2026001",
                environment.getRequiredProperty(STUDENT1_VARIABLE));

        assertCredential(
                "2026002",
                environment.getRequiredProperty(STUDENT2_VARIABLE));

        assertTrue(courses.findByCodeIgnoreCase("EI").isPresent());
        assertTrue(courseUnits.findByCode("PROG").isPresent());
        assertTrue(courseUnits.findByCode("BD").isPresent());
        assertTrue(courseUnits.findByCode("ES").isPresent());

        assertTrue(
                competencies.findByCode("PROGRAMMING").isPresent());

        assertTrue(
                competencies.findByCode("DATABASES").isPresent());

        assertTrue(
                competencies.findByCode("SOFTWARE_ENGINEERING")
                        .isPresent());
    }

    @Test
    void preservesExistingCredentialsWithoutReset()
            throws Exception {

        MockEnvironment initial = validEnvironment();

        runDemo(initial);

        String teacherHash = account("professor").getPasswordHash();
        String student1Hash = account("2026001").getPasswordHash();
        String student2Hash = account("2026002").getPasswordHash();

        long accountCount = userAccounts.count();
        long studentCount = students.count();

        runDemo(validEnvironment());

        assertEquals(
                teacherHash,
                account("professor").getPasswordHash());

        assertEquals(
                student1Hash,
                account("2026001").getPasswordHash());

        assertEquals(
                student2Hash,
                account("2026002").getPasswordHash());

        assertEquals(accountCount, userAccounts.count());
        assertEquals(studentCount, students.count());
    }

    @Test
    void replacesExistingCredentialsWhenResetIsEnabled()
            throws Exception {

        MockEnvironment initial = validEnvironment();

        runDemo(initial);

        Long teacherId = account("professor").getId();
        Long student1Id = account("2026001").getId();
        Long student2Id = account("2026002").getId();

        MockEnvironment replacement = validEnvironment()
                .withProperty(RESET_VARIABLE, "true");

        runDemo(replacement);

        assertEquals(teacherId, account("professor").getId());
        assertEquals(student1Id, account("2026001").getId());
        assertEquals(student2Id, account("2026002").getId());

        assertCredential(
                "professor",
                replacement.getRequiredProperty(TEACHER_VARIABLE));

        assertCredential(
                "2026001",
                replacement.getRequiredProperty(STUDENT1_VARIABLE));

        assertCredential(
                "2026002",
                replacement.getRequiredProperty(STUDENT2_VARIABLE));

        assertFalse(passwordEncoder.matches(
                initial.getRequiredProperty(TEACHER_VARIABLE),
                account("professor").getPasswordHash()));

        assertFalse(passwordEncoder.matches(
                initial.getRequiredProperty(STUDENT1_VARIABLE),
                account("2026001").getPasswordHash()));

        assertFalse(passwordEncoder.matches(
                initial.getRequiredProperty(STUDENT2_VARIABLE),
                account("2026002").getPasswordHash()));
    }

    @Test
    void rejectsInvalidDemoCredentials() {

        String[] invalidValues = {
                "",
                "       ",
                "1234567",
                "x".repeat(73),
                "\u20AC".repeat(25)
        };

        for (String invalid : invalidValues) {

            MockEnvironment environment = validEnvironment()
                    .withProperty(TEACHER_VARIABLE, invalid);

            assertThrows(
                    IllegalStateException.class,
                    () -> runDemo(environment));
        }

        assertFalse(
                userAccounts.existsByUsernameIgnoreCase("professor"));
    }

    @Test
    void rejectsMissingEnvironmentVariables() {

        MockEnvironment environment = new MockEnvironment();

        assertThrows(
                IllegalStateException.class,
                () -> runDemo(environment));
    }

    @Test
    void rejectsExistingAccountWithIncorrectRole() {

        userAccounts.save(new UserAccount(
                "professor",
                passwordEncoder.encode(generateCredential()),
                "ROLE_STUDENT",
                null
        ));

        assertThrows(
                IllegalStateException.class,
                () -> runDemo(validEnvironment()));
    }

    @Test
    void rejectsExistingAccountWithIncorrectStudentAssociation() {

        DegreeCourse course = courses.save(new DegreeCourse(
                "EI",
                "Engenharia Informatica",
                180
        ));

        Student incorrectStudent = students.save(new Student(
                "2026002",
                "Estudante de Teste",
                "demo-test@example.org",
                1,
                course
        ));

        userAccounts.save(new UserAccount(
                "2026001",
                passwordEncoder.encode(generateCredential()),
                "ROLE_STUDENT",
                incorrectStudent
        ));

        assertThrows(
                IllegalStateException.class,
                () -> runDemo(validEnvironment()));
    }

    @Test
    void permitsEqualCredentialsForDemoStudents()
            throws Exception {

        String sharedCredential = generateCredential();

        MockEnvironment environment = validEnvironment()
                .withProperty(
                        STUDENT1_VARIABLE,
                        sharedCredential)
                .withProperty(
                        STUDENT2_VARIABLE,
                        sharedCredential);

        runDemo(environment);

        assertCredential("2026001", sharedCredential);
        assertCredential("2026002", sharedCredential);
    }

    private MockEnvironment validEnvironment() {

        return new MockEnvironment()
                .withProperty(
                        TEACHER_VARIABLE,
                        generateCredential())
                .withProperty(
                        STUDENT1_VARIABLE,
                        generateCredential())
                .withProperty(
                        STUDENT2_VARIABLE,
                        generateCredential());
    }

    private String generateCredential() {
        return UUID.randomUUID().toString();
    }

    private UserAccount account(String username) {

        return userAccounts.findByUsernameIgnoreCase(username)
                .orElseThrow();
    }

    private void assertCredential(
            String username,
            String credential) {

        UserAccount account = account(username);

        assertTrue(account.isEnabled());

        assertFalse(
                credential.equals(account.getPasswordHash()));

        assertTrue(passwordEncoder.matches(
                credential,
                account.getPasswordHash()));
    }

    private void runDemo(MockEnvironment environment)
            throws Exception {

        DemoDataConfig config = new DemoDataConfig();

        config.demoData(
                courses,
                students,
                courseUnits,
                competencies,
                userAccounts,
                passwordEncoder,
                environment
        ).run();
    }
}
