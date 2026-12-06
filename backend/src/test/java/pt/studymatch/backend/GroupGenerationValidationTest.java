package pt.studymatch.backend;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import pt.studymatch.backend.exception.ResourceNotFoundException;
import pt.studymatch.backend.model.ContextParticipant;
import pt.studymatch.backend.model.GroupFormationContext;
import pt.studymatch.backend.model.Student;
import pt.studymatch.backend.repository.ContextParticipantRepository;
import pt.studymatch.backend.repository.GroupFormationContextRepository;
import pt.studymatch.backend.repository.GroupGenerationRepository;
import pt.studymatch.backend.repository.GroupMembershipRepository;
import pt.studymatch.backend.repository.StudentGroupRepository;
import pt.studymatch.backend.service.GroupGenerationService;
import pt.studymatch.backend.service.PlannedGroup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GroupGenerationValidationTest {

    private GroupFormationContextRepository contexts;
    private ContextParticipantRepository participants;
    private GroupGenerationRepository generations;
    private StudentGroupRepository groups;
    private GroupMembershipRepository memberships;

    private GroupGenerationService service;
    private GroupFormationContext context;

    @BeforeEach
    void setUp() {

        contexts = mock(GroupFormationContextRepository.class);
        participants = mock(ContextParticipantRepository.class);
        generations = mock(GroupGenerationRepository.class);
        groups = mock(StudentGroupRepository.class);
        memberships = mock(GroupMembershipRepository.class);

        context = mock(GroupFormationContext.class);

        when(contexts.findById(1L))
                .thenReturn(Optional.of(context));

        service = new GroupGenerationService(
                contexts,
                participants,
                generations,
                groups,
                memberships
        );
    }

    @ParameterizedTest
    @MethodSource("invalidMetadata")
    void shouldRejectInvalidMetadata(
            String version,
            String strategy,
            String parameters) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.saveFromMatching(
                        1L,
                        List.of(validGroup()),
                        version,
                        strategy,
                        parameters
                )
        );

        verifyNoInteractions(
                participants,
                generations,
                groups,
                memberships
        );
    }

    static Stream<Arguments> invalidMetadata() {

        return Stream.of(
                Arguments.of(null, "BALANCED", null),
                Arguments.of(" ", "BALANCED", null),
                Arguments.of("v".repeat(51), "BALANCED", null),
                Arguments.of("1.0", null, null),
                Arguments.of("1.0", " ", null),
                Arguments.of("1.0", "S".repeat(101), null),
                Arguments.of("1.0", "BALANCED", "P".repeat(2001))
        );
    }

    @ParameterizedTest
    @MethodSource("invalidPlans")
    void shouldRejectInvalidGroupPlans(
            List<PlannedGroup> plannedGroups,
            String expectedMessage) {

        prepareEligibleStudents(
                "A", "B", "C", "D", "E"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.saveFromMatching(
                                1L,
                                plannedGroups,
                                "1.0",
                                "BALANCED",
                                "test=true"
                        )
                );

        assertTrue(
                exception.getMessage()
                        .contains(expectedMessage)
        );

        verifyNoInteractions(
                generations,
                groups,
                memberships
        );
    }

    static Stream<Arguments> invalidPlans() {

        List<String> validNumbers =
                List.of("A", "B", "C", "D", "E");

        return Stream.of(

                Arguments.of(
                        null,
                        "Nao foram propostos grupos"
                ),

                Arguments.of(
                        List.of(),
                        "Nao foram propostos grupos"
                ),

                Arguments.of(
                        Collections.singletonList(null),
                        "Grupo invalido"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                null, 80.0, "Teste"
                        )),
                        "Grupo invalido"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                List.of("A", "B", "C"),
                                80.0,
                                "Teste"
                        )),
                        "Cada grupo deve ter 4 ou 5"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                validNumbers,
                                80.0,
                                "X".repeat(2001)
                        )),
                        "Explicacao demasiado longa"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                validNumbers,
                                Double.NaN,
                                "Teste"
                        )),
                        "Indicador de equilibrio invalido"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                List.of("A", "B", "C", "A"),
                                80.0,
                                "Teste"
                        )),
                        "Estudante atribuido mais do que uma vez"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                List.of("A", "B", "C", "X"),
                                80.0,
                                "Teste"
                        )),
                        "Estudante nao elegivel"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                List.of("A", "B", "C", "D"),
                                80.0,
                                "Teste"
                        )),
                        "Nem todos os estudantes"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                Arrays.asList("A", "B", "C", null),
                                80.0,
                                "Teste"
                        )),
                        "Numero de estudante invalido"
                ),

                Arguments.of(
                        List.of(new PlannedGroup(
                                List.of("A", "B", "C", " "),
                                80.0,
                                "Teste"
                        )),
                        "Numero de estudante invalido"
                )
        );
    }

    @Test
    void shouldRejectDuplicateEligibleParticipants() {

        prepareEligibleStudents(
                "A", "B", "C", "D", "A"
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.saveFromMatching(
                        1L,
                        List.of(validGroup()),
                        "1.0",
                        "BALANCED",
                        null
                )
        );

        verifyNoInteractions(
                generations,
                groups,
                memberships
        );
    }

    @Test
    void shouldRejectMissingContext() {

        when(contexts.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.saveFromMatching(
                        99L,
                        List.of(validGroup()),
                        "1.0",
                        "BALANCED",
                        null
                )
        );

        verifyNoInteractions(
                participants,
                generations,
                groups,
                memberships
        );
    }

    private PlannedGroup validGroup() {

        return new PlannedGroup(
                List.of("A", "B", "C", "D", "E"),
                80.0,
                "Grupo de teste"
        );
    }

    private void prepareEligibleStudents(
            String... numbers) {

        List<ContextParticipant> eligible =
                Arrays.stream(numbers)
                        .map(number -> {

                            Student student =
                                    mock(Student.class);

                            when(student.getStudentNumber())
                                    .thenReturn(number);

                            return new ContextParticipant(
                                    context,
                                    student
                            );
                        })
                        .toList();

        when(participants.findByContextId(1L))
                .thenReturn(eligible);
    }
}
