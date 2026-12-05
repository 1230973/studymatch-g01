package pt.studymatch.backend;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import pt.studymatch.backend.dto.CompetencyScoreResponse;
import pt.studymatch.backend.dto.StudentProfileResponse;
import pt.studymatch.backend.service.MatchingProfileReader;
import pt.studymatch.backend.service.StudentProfileService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MatchingProfileReaderAdditionalTest {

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

    @ParameterizedTest
    @NullSource
    @ValueSource(doubles = {
            -1.0,
            Double.NaN,
            Double.POSITIVE_INFINITY
    })
    void shouldRejectInvalidScores(Double score) {

        when(studentProfileService.getStudentProfile("S001"))
                .thenReturn(new StudentProfileResponse(
                        "S001",
                        List.of(
                                new CompetencyScoreResponse(
                                        "PROG",
                                        "Programacao",
                                        score,
                                        1,
                                        "ACADEMIC"
                                )
                        )
                ));

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> reader.readProfiles(
                                List.of("S001")
                        )
                );

        assertEquals(
                "Pontuacao de competencia invalida.",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"INVALID"})
    void shouldRejectInvalidCompetencySources(
            String source) {

        when(studentProfileService.getStudentProfile("S001"))
                .thenReturn(new StudentProfileResponse(
                        "S001",
                        List.of(
                                new CompetencyScoreResponse(
                                        "PROG",
                                        "Programacao",
                                        80.0,
                                        1,
                                        source
                                )
                        )
                ));

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> reader.readProfiles(
                                List.of("S001")
                        )
                );

        assertEquals(
                "Origem de competencia invalida.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullStudentNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.readProfiles(
                        Arrays.asList("S001", null)
                )
        );

        verifyNoInteractions(studentProfileService);
    }
}
