
package pt.studymatch.backend;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.dto.GroupGenerationResponse;
import pt.studymatch.backend.dto.GroupMemberResponse;
import pt.studymatch.backend.dto.MyGroupResponse;

import pt.studymatch.backend.model.ContextParticipant;
import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.GroupFormationContext;
import pt.studymatch.backend.model.Student;

import pt.studymatch.backend.repository.ContextParticipantRepository;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.GroupFormationContextRepository;
import pt.studymatch.backend.repository.StudentRepository;

import pt.studymatch.backend.service.GroupGenerationService;
import pt.studymatch.backend.service.MyGroupsService;
import pt.studymatch.backend.service.PlannedGroup;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = StudyMatchApplication.class)
@ActiveProfiles("test")
@Transactional
class MyGroupsServiceTest {

    @Autowired
    private MyGroupsService myGroupsService;

    @Autowired
    private GroupGenerationService generationService;

    @Autowired
    private DegreeCourseRepository courses;

    @Autowired
    private StudentRepository students;

    @Autowired
    private GroupFormationContextRepository contexts;

    @Autowired
    private ContextParticipantRepository participants;

    @Test
    void shouldReturnOnlyGroupsBelongingToStudent() {

        Fixture fixture = createFixture();

        GroupGenerationResponse generation =
                saveGeneration(fixture);

        Student student = fixture.students().get(0);

        List<MyGroupResponse> result =
                myGroupsService.listForStudent(
                        student.getId()
                );

        assertEquals(1, result.size());

        MyGroupResponse group = result.get(0);

        assertEquals(
                fixture.contextId(),
                group.contextId()
        );

        assertEquals(
                "Contexto de teste",
                group.contextName()
        );

        assertEquals(
                generation.id(),
                group.generationId()
        );

        assertEquals(
                1,
                group.groupNumber()
        );

        assertEquals(
                80.0,
                group.balanceScore(),
                0.001
        );

        assertEquals(
                "Primeiro grupo",
                group.explanation()
        );

        List<String> members =
                group.members().stream()
                        .map(GroupMemberResponse::studentNumber)
                        .toList();

        assertEquals(
                fixture.numbers().subList(0, 4),
                members
        );

        assertFalse(
                members.contains(
                        fixture.numbers().get(4)
                )
        );
    }

    @Test
    void shouldReturnPreviousGenerations() {

        Fixture fixture = createFixture();

        GroupGenerationResponse first =
                saveGeneration(fixture);

        GroupGenerationResponse second =
                saveGeneration(fixture);

        List<MyGroupResponse> result =
                myGroupsService.listForStudent(
                        fixture.students().get(0).getId()
                );

        assertEquals(2, result.size());

        assertEquals(
                second.id(),
                result.get(0).generationId()
        );

        assertEquals(
                first.id(),
                result.get(1).generationId()
        );
    }

    @Test
    void shouldReturnEmptyListWithoutAssignments() {

        Fixture fixture = createFixture();

        List<MyGroupResponse> result =
                myGroupsService.listForStudent(
                        fixture.students().get(0).getId()
                );

        assertTrue(result.isEmpty());
    }

    private GroupGenerationResponse saveGeneration(
            Fixture fixture) {

        List<PlannedGroup> planned = List.of(

                new PlannedGroup(
                        fixture.numbers().subList(0, 4),
                        80.0,
                        "Primeiro grupo"
                ),

                new PlannedGroup(
                        fixture.numbers().subList(4, 8),
                        90.0,
                        "Segundo grupo"
                )
        );

        return generationService.saveFromMatching(
                fixture.contextId(),
                planned,
                "1.0",
                "BALANCED_COMPETENCIES",
                null
        );
    }

    private Fixture createFixture() {

        DegreeCourse course = courses.save(
                new DegreeCourse(
                        "MYGROUPSEI",
                        "Engenharia Informatica",
                        180
                )
        );

        GroupFormationContext context = contexts.save(
                new GroupFormationContext(
                        "Contexto de teste",
                        "Consulta dos grupos pelo aluno",
                        "professor-teste"
                )
        );

        List<Student> createdStudents =
                new ArrayList<>();

        List<String> numbers =
                new ArrayList<>();

        for (int i = 1; i <= 8; i++) {

            String number = "MYGROUP" + i;

            Student student = students.save(
                    new Student(
                            number,
                            "Estudante " + i,
                            "mygroup" + i + "@example.org",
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
                numbers
        );
    }

    private record Fixture(
            Long contextId,
            List<Student> students,
            List<String> numbers
    ) {
    }
}
