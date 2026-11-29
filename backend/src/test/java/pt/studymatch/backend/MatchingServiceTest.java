package pt.studymatch.backend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import pt.studymatch.backend.service.MatchingProfileReader;
import pt.studymatch.backend.service.MatchingService;
import pt.studymatch.backend.service.MatchingStudentProfile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MatchingServiceTest {

    private MatchingProfileReader profileReader;
    private MatchingService matchingService;

    @BeforeEach
    void setUp() {

        profileReader = mock(MatchingProfileReader.class);

        matchingService =
                new MatchingService(profileReader);
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 5, 8, 9, 10, 23})
    void shouldDistributeEveryStudentExactlyOnce(
            int studentCount) {

        List<MatchingStudentProfile> profiles =
                createProfiles(studentCount);

        List<String> numbers = getNumbers(profiles);

        when(profileReader.readProfiles(numbers))
                .thenReturn(profiles);

        List<List<MatchingStudentProfile>> groups =
                matchingService.distribute(numbers);

        assertValidDistribution(groups, numbers);
    }

    @Test
    void shouldRejectImpossibleGroupSizes() {

        List<String> numbers = List.of(
                "S001", "S002", "S003",
                "S004", "S005", "S006"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.distribute(numbers)
        );

        verifyNoInteractions(profileReader);
    }

    @Test
    void shouldBalanceComplementaryCompetencies() {

        List<MatchingStudentProfile> profiles =
                createComplementaryProfiles();

        List<String> numbers = getNumbers(profiles);

        when(profileReader.readProfiles(numbers))
                .thenReturn(profiles);

        List<List<MatchingStudentProfile>> groups =
                matchingService.distribute(numbers);

        assertEquals(2, groups.size());

        for (List<MatchingStudentProfile> group : groups) {

            assertEquals(
                    50.0,
                    averageCompetency(group, "PROG"),
                    0.001
            );

            assertEquals(
                    50.0,
                    averageCompetency(group, "BD"),
                    0.001
            );
        }

        assertValidDistribution(groups, numbers);
    }

    @Test
    void shouldProduceDeterministicResults() {

        List<MatchingStudentProfile> profiles =
                createComplementaryProfiles();

        List<String> numbers = getNumbers(profiles);

        List<MatchingStudentProfile> reversedProfiles =
                new ArrayList<>(profiles);

        Collections.reverse(reversedProfiles);

        List<String> reversedNumbers =
                getNumbers(reversedProfiles);

        when(profileReader.readProfiles(numbers))
                .thenReturn(profiles);

        when(profileReader.readProfiles(reversedNumbers))
                .thenReturn(reversedProfiles);

        assertEquals(
                matchingService.distribute(numbers),
                matchingService.distribute(reversedNumbers)
        );
    }

    @Test
    void shouldDistributeStudentsWithoutKnownCompetencies() {

        List<MatchingStudentProfile> profiles =
                IntStream.rangeClosed(1, 9)
                        .mapToObj(i ->
                                new MatchingStudentProfile(
                                        "S" + i,
                                        Map.of()
                                )
                        )
                        .toList();

        List<String> numbers = getNumbers(profiles);

        when(profileReader.readProfiles(numbers))
                .thenReturn(profiles);

        List<List<MatchingStudentProfile>> groups =
                matchingService.distribute(numbers);

        assertEquals(2, groups.size());

        assertValidDistribution(groups, numbers);
    }

    @Test
    void shouldIncludeKnownAndUnknownProfiles() {

        List<MatchingStudentProfile> profiles =
                new ArrayList<>(createProfiles(8));

        profiles.add(
                new MatchingStudentProfile(
                        "UNKNOWN",
                        Map.of()
                )
        );

        List<String> numbers = getNumbers(profiles);

        when(profileReader.readProfiles(numbers))
                .thenReturn(profiles);

        List<List<MatchingStudentProfile>> groups =
                matchingService.distribute(numbers);

        assertValidDistribution(groups, numbers);

        assertTrue(
                groups.stream()
                        .flatMap(List::stream)
                        .anyMatch(profile ->
                                profile.studentNumber()
                                        .equals("UNKNOWN")
                                && !profile.hasKnownCompetencies()
                        )
        );
    }

    private List<MatchingStudentProfile> createProfiles(
            int count) {

        return IntStream.rangeClosed(1, count)
                .mapToObj(i ->
                        new MatchingStudentProfile(
                                "S" + i,
                                Map.of(
                                        "PROG",
                                        (double) ((i * 13) % 101),
                                        "BD",
                                        (double) ((i * 17) % 101)
                                )
                        )
                )
                .toList();
    }

    private List<MatchingStudentProfile>
            createComplementaryProfiles() {

        return List.of(
                new MatchingStudentProfile(
                        "A", Map.of("PROG", 100.0, "BD", 0.0)
                ),
                new MatchingStudentProfile(
                        "B", Map.of("PROG", 0.0, "BD", 100.0)
                ),
                new MatchingStudentProfile(
                        "C", Map.of("PROG", 100.0, "BD", 0.0)
                ),
                new MatchingStudentProfile(
                        "D", Map.of("PROG", 0.0, "BD", 100.0)
                ),
                new MatchingStudentProfile(
                        "E", Map.of("PROG", 100.0, "BD", 0.0)
                ),
                new MatchingStudentProfile(
                        "F", Map.of("PROG", 0.0, "BD", 100.0)
                ),
                new MatchingStudentProfile(
                        "G", Map.of("PROG", 100.0, "BD", 0.0)
                ),
                new MatchingStudentProfile(
                        "H", Map.of("PROG", 0.0, "BD", 100.0)
                )
        );
    }

    private List<String> getNumbers(
            List<MatchingStudentProfile> profiles) {

        return profiles.stream()
                .map(MatchingStudentProfile::studentNumber)
                .toList();
    }

    private double averageCompetency(
            List<MatchingStudentProfile> group,
            String competencyCode) {

        return group.stream()
                .filter(profile ->
                        profile.knownScores()
                                .containsKey(competencyCode)
                )
                .mapToDouble(profile ->
                        profile.knownScores()
                                .get(competencyCode)
                )
                .average()
                .orElseThrow();
    }

    private void assertValidDistribution(
            List<List<MatchingStudentProfile>> groups,
            List<String> expectedNumbers) {

        assertTrue(
                groups.stream()
                        .allMatch(group ->
                                group.size() == 4
                                || group.size() == 5
                        )
        );

        List<String> assignedNumbers =
                groups.stream()
                        .flatMap(List::stream)
                        .map(MatchingStudentProfile::studentNumber)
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
}
