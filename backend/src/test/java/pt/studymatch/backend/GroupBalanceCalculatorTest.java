package pt.studymatch.backend;

import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import pt.studymatch.backend.service.GroupBalanceCalculator;
import pt.studymatch.backend.service.MatchingProfileReader;
import pt.studymatch.backend.service.MatchingService;
import pt.studymatch.backend.service.MatchingStudentProfile;
import pt.studymatch.backend.service.PlannedGroup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GroupBalanceCalculatorTest {

    @Test
    void shouldReturnMaximumScoreForBalancedGroups() {

        List<MatchingStudentProfile> groupOne =
                createGroup(
                        "A",
                        Map.of("PROG", 70.0, "BD", 80.0)
                );

        List<MatchingStudentProfile> groupTwo =
                createGroup(
                        "B",
                        Map.of("PROG", 70.0, "BD", 80.0)
                );

        List<PlannedGroup> result =
                GroupBalanceCalculator.calculate(
                        List.of(groupOne, groupTwo)
                );

        assertEquals(2, result.size());

        for (PlannedGroup group : result) {

            assertEquals(
                    100.0,
                    group.balanceScore(),
                    0.001
            );

            assertEquals(4, group.studentNumbers().size());

            assertTrue(
                    group.explanation().contains("100.00/100")
            );
        }
    }

    @Test
    void shouldIdentifyUnbalancedGroups() {

        List<MatchingStudentProfile> groupOne =
                createGroup("A", Map.of("PROG", 100.0));

        List<MatchingStudentProfile> groupTwo =
                createGroup("B", Map.of("PROG", 0.0));

        List<PlannedGroup> result =
                GroupBalanceCalculator.calculate(
                        List.of(groupOne, groupTwo)
                );

        for (PlannedGroup group : result) {

            assertEquals(
                    50.0,
                    group.balanceScore(),
                    0.001
            );
        }
    }

    @Test
    void shouldCalculateScoreUsingOnlyKnownCompetencies() {

        List<MatchingStudentProfile> groupOne = List.of(
                new MatchingStudentProfile(
                        "A1", Map.of("PROG", 80.0)
                ),
                new MatchingStudentProfile("A2", Map.of()),
                new MatchingStudentProfile("A3", Map.of()),
                new MatchingStudentProfile("A4", Map.of())
        );

        List<MatchingStudentProfile> groupTwo = List.of(
                new MatchingStudentProfile(
                        "B1",
                        Map.of("PROG", 80.0, "BD", 60.0)
                ),
                new MatchingStudentProfile("B2", Map.of()),
                new MatchingStudentProfile("B3", Map.of()),
                new MatchingStudentProfile("B4", Map.of())
        );

        List<PlannedGroup> result =
                GroupBalanceCalculator.calculate(
                        List.of(groupOne, groupTwo)
                );

        assertEquals(
                100.0,
                result.get(0).balanceScore(),
                0.001
        );

        assertTrue(
                result.get(0).explanation()
                        .contains("12.50%")
        );

        assertTrue(
                result.get(0).explanation()
                        .contains("1/2")
        );
    }

    @Test
    void shouldReturnNullWhenNoCompetenciesAreKnown() {

        List<MatchingStudentProfile> unknownGroup =
                createGroup("A", Map.of());

        List<MatchingStudentProfile> knownGroup =
                createGroup("B", Map.of("PROG", 75.0));

        List<PlannedGroup> result =
                GroupBalanceCalculator.calculate(
                        List.of(unknownGroup, knownGroup)
                );

        assertNull(result.get(0).balanceScore());

        assertTrue(
                result.get(0).explanation()
                        .contains("Sem dados")
        );

        assertEquals(
                100.0,
                result.get(1).balanceScore(),
                0.001
        );

        List<PlannedGroup> allUnknown =
                GroupBalanceCalculator.calculate(
                        List.of(unknownGroup)
                );

        assertNull(allUnknown.get(0).balanceScore());
    }

    @Test
    void shouldPreserveRealZeroScores() {

        List<MatchingStudentProfile> group =
                createGroup("A", Map.of("PROG", 0.0));

        PlannedGroup result =
                GroupBalanceCalculator.calculate(
                        List.of(group)
                ).get(0);

        assertNotNull(result.balanceScore());

        assertEquals(
                100.0,
                result.balanceScore(),
                0.001
        );

        assertTrue(
                result.explanation().contains(
                        "Cobertura dos dados: 100.00%"
                )
        );
    }

    @Test
    void shouldProduceBalancedPlannedGroupsOfDifferentSizes() {

        MatchingProfileReader reader =
                mock(MatchingProfileReader.class);

        MatchingService matchingService =
                new MatchingService(reader);

        List<MatchingStudentProfile> profiles =
                IntStream.rangeClosed(1, 9)
                        .mapToObj(i ->
                                new MatchingStudentProfile(
                                        "S" + i,
                                        i % 2 == 1
                                                ? Map.of(
                                                        "PROG", 100.0,
                                                        "BD", 0.0
                                                )
                                                : Map.of(
                                                        "PROG", 0.0,
                                                        "BD", 100.0
                                                )
                                )
                        )
                        .toList();

        List<String> numbers = profiles.stream()
                .map(MatchingStudentProfile::studentNumber)
                .toList();

        when(reader.readProfiles(numbers))
                .thenReturn(profiles);

        List<PlannedGroup> result =
                matchingService.planGroups(numbers);

        assertEquals(2, result.size());

        assertEquals(
                5,
                result.get(0).studentNumbers().size()
        );

        assertEquals(
                4,
                result.get(1).studentNumbers().size()
        );

        List<String> assignedStudents =
                result.stream()
                        .flatMap(group ->
                                group.studentNumbers().stream()
                        )
                        .toList();

        assertEquals(9, assignedStudents.size());

        assertEquals(
                new HashSet<>(numbers),
                new HashSet<>(assignedStudents)
        );

        for (PlannedGroup group : result) {

            assertNotNull(group.balanceScore());

            assertTrue(group.balanceScore() >= 85.0);

            assertNotNull(group.explanation());

            assertFalse(group.explanation().isBlank());
        }
    }

    private List<MatchingStudentProfile> createGroup(
            String prefix,
            Map<String, Double> scores) {

        return IntStream.rangeClosed(1, 4)
                .mapToObj(i ->
                        new MatchingStudentProfile(
                                prefix + i,
                                scores
                        )
                )
                .toList();
    }
}
