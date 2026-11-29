package pt.studymatch.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.dto.CompetencyScoreResponse;
import pt.studymatch.backend.dto.StudentProfileResponse;

@Service
public class MatchingProfileReader {

    private final StudentProfileService studentProfileService;

    public MatchingProfileReader(
            StudentProfileService studentProfileService) {

        this.studentProfileService = studentProfileService;
    }

    @Transactional(readOnly = true)
    public List<MatchingStudentProfile> readProfiles(
            List<String> studentNumbers) {

        Set<String> uniqueNumbers =
                validateStudentNumbers(studentNumbers);

        List<MatchingStudentProfile> profiles =
                new ArrayList<>();

        for (String studentNumber : uniqueNumbers) {

            StudentProfileResponse response =
                    studentProfileService.getStudentProfile(
                            studentNumber
                    );

            profiles.add(convertProfile(response));
        }

        return List.copyOf(profiles);
    }

    private Set<String> validateStudentNumbers(
            List<String> studentNumbers) {

        if (studentNumbers == null) {
            throw new IllegalArgumentException(
                    "A lista de estudantes nao pode ser nula."
            );
        }

        Set<String> uniqueNumbers = new TreeSet<>();

        for (String studentNumber : studentNumbers) {

            String normalized =
                    normalizeStudentNumber(studentNumber);

            if (!uniqueNumbers.add(normalized)) {

                throw new IllegalArgumentException(
                        "Estudante repetido: " + normalized
                );
            }
        }

        return uniqueNumbers;
    }

    private String normalizeStudentNumber(
            String studentNumber) {

        if (studentNumber == null
                || studentNumber.isBlank()) {

            throw new IllegalArgumentException(
                    "Numero de estudante invalido."
            );
        }

        return studentNumber.trim()
                .toUpperCase(Locale.ROOT);
    }

    private MatchingStudentProfile convertProfile(
            StudentProfileResponse response) {

        Map<String, Double> knownScores = new TreeMap<>();

        for (CompetencyScoreResponse competency :
                response.competencies()) {

            if ("UNKNOWN".equals(competency.source())) {
                continue;
            }

            validateSource(competency.source());

            Double score =
                    validateScore(competency.score());

            knownScores.put(competency.code(), score);
        }

        return new MatchingStudentProfile(
                response.studentNumber(),
                knownScores
        );
    }

    private void validateSource(String source) {

        if (!"ACADEMIC".equals(source)
                && !"COLD_START".equals(source)) {

            throw new IllegalStateException(
                    "Origem de competencia invalida."
            );
        }
    }

    private Double validateScore(Double score) {

        if (score == null
                || !Double.isFinite(score)
                || score < 0
                || score > 100) {

            throw new IllegalStateException(
                    "Pontuacao de competencia invalida."
            );
        }

        return score;
    }
}
