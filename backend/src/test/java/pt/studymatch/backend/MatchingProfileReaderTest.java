package pt.studymatch.backend;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pt.studymatch.backend.dto.CompetencyScoreResponse;
import pt.studymatch.backend.dto.StudentProfileResponse;
import pt.studymatch.backend.service.MatchingProfileReader;
import pt.studymatch.backend.service.MatchingStudentProfile;
import pt.studymatch.backend.service.StudentProfileService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MatchingProfileReaderTest {

    private StudentProfileService studentProfileService;
    private MatchingProfileReader reader;

    @BeforeEach
    void setUp() {

        studentProfileService =
                mock(StudentProfileService.class);

        reader = new MatchingProfileReader(
                studentProfileService
        );
    }

    @Test
    void shouldUseAcademicAndColdStartScores() {

        when(studentProfileService.getStudentProfile("S001"))
                .thenReturn(new StudentProfileResponse(
                        "S001",
                        List.of(
                                new CompetencyScoreResponse(
                                        "PROG",
                                        "Programacao",
                                        85.0,
                                        2,
                                        "ACADEMIC"
                                ),
                                new CompetencyScoreResponse(
                                        "BD",
                                        "Bases de Dados",
                                        75.0,
                                        0,
                                        "COLD_START"
                                ),
                                new CompetencyScoreResponse(
                                        "ES",
                                        "Engenharia de Software",
                                        null,
                                        0,
                                        "UNKNOWN"
                                )
                        )
                ));

        MatchingStudentProfile profile =
                reader.readProfiles(List.of("S001")).get(0);

        assertEquals("S001", profile.studentNumber());

        assertEquals(
                Map.of("PROG", 85.0, "BD", 75.0),
                profile.knownScores()
        );

        assertFalse(profile.knownScores().containsKey("ES"));

        assertEquals(
                80.0,
                profile.averageScore().orElseThrow(),
                0.001
        );

        assertTrue(profile.hasKnownCompetencies());
    }

    @Test
    void shouldNotTreatUnknownCompetenciesAsZero() {

        when(studentProfileService.getStudentProfile("S002"))
                .thenReturn(new StudentProfileResponse(
                        "S002",
                        List.of(
                                new CompetencyScoreResponse(
                                        "PROG",
                                        "Programacao",
                                        null,
                                        0,
                                        "UNKNOWN"
                                )
                        )
                ));

        MatchingStudentProfile profile =
                reader.readProfiles(List.of("S002")).get(0);

        assertTrue(profile.knownScores().isEmpty());

        assertTrue(profile.averageScore().isEmpty());

        assertFalse(profile.hasKnownCompetencies());
    }

    @Test
    void shouldPreserveRealZeroScores() {

        when(studentProfileService.getStudentProfile("S003"))
                .thenReturn(new StudentProfileResponse(
                        "S003",
                        List.of(
                                new CompetencyScoreResponse(
                                        "PROG",
                                        "Programacao",
                                        0.0,
                                        1,
                                        "ACADEMIC"
                                )
                        )
                ));

        MatchingStudentProfile profile =
                reader.readProfiles(List.of("S003")).get(0);

        assertEquals(
                0.0,
                profile.averageScore().orElseThrow(),
                0.001
        );

        assertTrue(profile.hasKnownCompetencies());
    }

    @Test
    void shouldRejectRepeatedStudents() {

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.readProfiles(
                        List.of("S001", " s001 ")
                )
        );

        verifyNoInteractions(studentProfileService);
    }

    @Test
    void shouldRejectBlankStudentNumbers() {

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.readProfiles(
                        List.of("S001", " ")
                )
        );

        verifyNoInteractions(studentProfileService);
    }

    @Test
    void shouldRejectNullStudentList() {

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.readProfiles(null)
        );

        verifyNoInteractions(studentProfileService);
    }

    @Test
    void shouldReturnProfilesInStableOrder() {

        when(studentProfileService.getStudentProfile("S001"))
                .thenReturn(new StudentProfileResponse(
                        "S001", List.of()
                ));

        when(studentProfileService.getStudentProfile("S002"))
                .thenReturn(new StudentProfileResponse(
                        "S002", List.of()
                ));

        List<MatchingStudentProfile> profiles =
                reader.readProfiles(
                        List.of("s002", " S001 ")
                );

        assertEquals(
                List.of("S001", "S002"),
                profiles.stream()
                        .map(MatchingStudentProfile::studentNumber)
                        .toList()
        );

        verify(studentProfileService)
                .getStudentProfile("S001");

        verify(studentProfileService)
                .getStudentProfile("S002");
    }

    @Test
    void shouldRejectInvalidCompetencyScores() {

        when(studentProfileService.getStudentProfile("S001"))
                .thenReturn(new StudentProfileResponse(
                        "S001",
                        List.of(
                                new CompetencyScoreResponse(
                                        "PROG",
                                        "Programacao",
                                        120.0,
                                        1,
                                        "ACADEMIC"
                                )
                        )
                ));

        assertThrows(
                IllegalStateException.class,
                () -> reader.readProfiles(List.of("S001"))
        );
    }
}
