package pt.studymatch.backend.service;

import java.util.Collections;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;

public record MatchingStudentProfile(
        String studentNumber,
        Map<String, Double> knownScores
) {

    public MatchingStudentProfile {
        knownScores = Collections.unmodifiableMap(
                new TreeMap<>(knownScores)
        );
    }

    public OptionalDouble averageScore() {
        return knownScores.values()
                .stream()
                .mapToDouble(Double::doubleValue)
                .average();
    }

    public boolean hasKnownCompetencies() {
        return !knownScores.isEmpty();
    }
}
