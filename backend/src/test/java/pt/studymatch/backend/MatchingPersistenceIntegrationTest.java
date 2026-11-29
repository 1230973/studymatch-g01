package pt.studymatch.backend;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.dto.GroupGenerationResponse;
import pt.studymatch.backend.dto.GroupMemberResponse;
import pt.studymatch.backend.dto.StudentGroupResponse;

import pt.studymatch.backend.model.AcademicRecord;
import pt.studymatch.backend.model.ColdStartAnswer;
import pt.studymatch.backend.model.Competency;
import pt.studymatch.backend.model.ContextParticipant;
import pt.studymatch.backend.model.CourseUnit;
import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.GroupFormationContext;
import pt.studymatch.backend.model.Student;

import pt.studymatch.backend.repository.AcademicRecordRepository;
import pt.studymatch.backend.repository.ColdStartAnswerRepository;
import pt.studymatch.backend.repository.CompetencyRepository;
import pt.studymatch.backend.repository.ContextParticipantRepository;
import pt.studymatch.backend.repository.CourseUnitRepository;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.GroupFormationContextRepository;
import pt.studymatch.backend.repository.StudentRepository;

import pt.studymatch.backend.service.GroupGenerationService;
import pt.studymatch.backend.service.MatchingProfileReader;
import pt.studymatch.backend.service.MatchingService;
import pt.studymatch.backend.service.MatchingStudentProfile;
import pt.studymatch.backend.service.PlannedGroup;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MatchingPersistenceIntegrationTest {

    @Autowired
    private MatchingService matchingService;

    @Autowired
    private MatchingProfileReader profileReader;

    @Autowired
    private GroupGenerationService generationService;

    @Autowired
    private DegreeCourseRepository courses;

    @Autowired
    private StudentRepository students;

    @Autowired
    private CompetencyRepository competencies;

    @Autowired
    private CourseUnitRepository courseUnits;

    @Autowired
    private AcademicRecordRepository academicRecords;

    @Autowired
    private ColdStartAnswerRepository coldStartAnswers;

    @Autowired
    private GroupFormationContextRepository contexts;

    @Autowired
    private ContextParticipantRepository participants;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldGenerateAndPersistGroupsUsingRealProfiles() {

        Fixture fixture = createFixture(9);

        for (int i = 0; i < 4; i++) {

            academicRecords.save(
                    new AcademicRecord(
                            fixture.students().get(i),
                            fixture.courseUnit(),
                            new BigDecimal("16"),
                            "2026/2027",
                            1
                    )
            );
        }

        for (int i = 4; i < 8; i++) {

            coldStartAnswers.save(
                    new ColdStartAnswer(
                            fixture.students().get(i),
                            fixture.competency(),
                            4
                    )
            );
        }

        List<MatchingStudentProfile> profiles =
                profileReader.readProfiles(fixture.numbers());

        assertEquals(
                80.0,
                profiles.get(0).knownScores().get("MATCHPROG"),
                0.001
        );

        assertEquals(
                75.0,
                profiles.get(4).knownScores().get("MATCHPROG"),
                0.001
        );

        assertFalse(
                profiles.get(8).hasKnownCompetencies()
        );

        List<PlannedGroup> planned =
                matchingService.planGroups(fixture.numbers());

        GroupGenerationResponse saved =
                saveGeneration(fixture, planned);

        entityManager.flush();
        entityManager.clear();

        GroupGenerationResponse loaded =
                generationService.find(
                        fixture.contextId(),
                        saved.id()
                );

        assertEquals(2, loaded.groups().size());

        assertEquals(
                5,
                loaded.groups().get(0).members().size()
        );

        assertEquals(
                4,
                loaded.groups().get(1).members().size()
        );

        assertAllStudentsAssigned(loaded, fixture.numbers());

        for (int i = 0; i < planned.size(); i++) {

            PlannedGroup expected = planned.get(i);

            StudentGroupResponse actual =
                    loaded.groups().get(i);

            assertEquals(
                    expected.studentNumbers(),
                    actual.members().stream()
                            .map(GroupMemberResponse::studentNumber)
                            .toList()
            );

            assertEquals(
                    expected.balanceScore(),
                    actual.balanceScore()
            );

            assertEquals(
                    expected.explanation(),
                    actual.explanation()
            );
        }
    }

    @Test
    void shouldChangeDistributionWhenCompetenciesChange() {

        Fixture fixture = createFixture(8);

        List<PlannedGroup> initial =
                matchingService.planGroups(fixture.numbers());

        for (int i = 0; i < 8; i++) {

            int rating = i % 2 == 0 ? 5 : 1;

            coldStartAnswers.save(
                    new ColdStartAnswer(
                            fixture.students().get(i),
                            fixture.competency(),
                            rating
                    )
            );
        }

        List<PlannedGroup> updated =
                matchingService.planGroups(fixture.numbers());

        assertNotEquals(
                initial.stream()
                        .map(PlannedGroup::studentNumbers)
                        .toList(),
                updated.stream()
                        .map(PlannedGroup::studentNumbers)
                        .toList()
        );

        Set<String> highScores = Set.of(
                fixture.numbers().get(0),
                fixture.numbers().get(2),
                fixture.numbers().get(4),
                fixture.numbers().get(6)
        );

        for (PlannedGroup group : updated) {

            long highScoreCount =
                    group.studentNumbers().stream()
                            .filter(highScores::contains)
                            .count();

            assertEquals(2, highScoreCount);

            assertEquals(
                    100.0,
                    group.balanceScore(),
                    0.001
            );
        }
    }

    @Test
    void shouldPreserveHistoricalGenerationAfterProfileChanges() {

        Fixture fixture = createFixture(4);

        GroupGenerationResponse first =
                saveGeneration(
                        fixture,
                        matchingService.planGroups(
                                fixture.numbers()
                        )
                );

        assertNull(
                first.groups().get(0).balanceScore()
        );

        coldStartAnswers.save(
                new ColdStartAnswer(
                        fixture.students().get(0),
                        fixture.competency(),
                        4
                )
        );

        GroupGenerationResponse second =
                saveGeneration(
                        fixture,
                        matchingService.planGroups(
                                fixture.numbers()
                        )
                );

        entityManager.flush();
        entityManager.clear();

        assertNotEquals(first.id(), second.id());

        assertEquals(
                2,
                generationService.list(
                        fixture.contextId()
                ).size()
        );

        GroupGenerationResponse original =
                generationService.find(
                        fixture.contextId(),
                        first.id()
                );

        assertNull(
                original.groups().get(0).balanceScore()
        );

        assertEquals(
                first.groups().get(0).explanation(),
                original.groups().get(0).explanation()
        );

        assertEquals(
                100.0,
                second.groups().get(0).balanceScore(),
                0.001
        );
    }

    @Test
    void shouldRejectImpossibleDistribution() {

        Fixture fixture = createFixture(6);

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.planGroups(
                        fixture.numbers()
                )
        );

        assertTrue(
                generationService.list(
                        fixture.contextId()
                ).isEmpty()
        );
    }

    @Test
    void shouldRejectRepeatedStudents() {

        Fixture fixture = createFixture(4);

        List<String> invalidNumbers = List.of(
                fixture.numbers().get(0),
                fixture.numbers().get(1),
                fixture.numbers().get(2),
                fixture.numbers().get(0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.planGroups(
                        invalidNumbers
                )
        );

        assertTrue(
                generationService.list(
                        fixture.contextId()
                ).isEmpty()
        );
    }

    private GroupGenerationResponse saveGeneration(
            Fixture fixture,
            List<PlannedGroup> planned) {

        return generationService.saveFromMatching(
                fixture.contextId(),
                planned,
                "1.0",
                "BALANCED_COMPETENCIES",
                null
        );
    }

    private void assertAllStudentsAssigned(
            GroupGenerationResponse generation,
            List<String> expectedNumbers) {

        List<String> assignedNumbers =
                generation.groups().stream()
                        .flatMap(group ->
                                group.members().stream()
                        )
                        .map(GroupMemberResponse::studentNumber)
                        .toList();

        assertEquals(
                expectedNumbers.size(),
                assignedNumbers.size()
        );

        assertEquals(
                assignedNumbers.size(),
                new HashSet<>(assignedNumbers).size()
        );

        assertEquals(
                new HashSet<>(expectedNumbers),
                new HashSet<>(assignedNumbers)
        );
    }

    private Fixture createFixture(int amount) {

        DegreeCourse course = courses.save(
                new DegreeCourse(
                        "MATCHEI",
                        "Engenharia Informatica Matching",
                        180
                )
        );

        Competency competency = competencies.save(
                new Competency(
                        "MATCHPROG",
                        "Programacao Matching"
                )
        );

        CourseUnit unit = new CourseUnit(
                "MATCHUC",
                "Programacao"
        );

        unit.setCompetency(competency);

        unit = courseUnits.save(unit);

        GroupFormationContext context = contexts.save(
                new GroupFormationContext(
                        "Teste de Matching",
                        "Teste de integracao",
                        "professor-teste"
                )
        );

        List<Student> createdStudents = new ArrayList<>();

        List<String> numbers = new ArrayList<>();

        for (int i = 1; i <= amount; i++) {

            String number = String.format(
                    "MATCH%04d", i
            );

            Student student = students.save(
                    new Student(
                            number,
                            "Estudante Matching " + i,
                            "matching" + i + "@example.org",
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

            createdStudents.add(student);

            numbers.add(number);
        }

        return new Fixture(
                context.getId(),
                createdStudents,
                numbers,
                competency,
                unit
        );
    }

    private record Fixture(
            Long contextId,
            List<Student> students,
            List<String> numbers,
            Competency competency,
            CourseUnit courseUnit
    ) {
    }
}
