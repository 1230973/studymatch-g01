package pt.studymatch.backend.service;

import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class GroupBalanceCalculator {

    private GroupBalanceCalculator() {
    }

    public static List<PlannedGroup> calculate(
            List<List<MatchingStudentProfile>> groups) {

        List<MatchingStudentProfile> allStudents =
                groups.stream()
                        .flatMap(List::stream)
                        .toList();

        Map<String, Double> globalAverages =
                calculateAverages(allStudents);

        List<PlannedGroup> result = new ArrayList<>();

        for (List<MatchingStudentProfile> group : groups) {

            result.add(
                    evaluateGroup(group, globalAverages)
            );
        }

        return List.copyOf(result);
    }

    static Map<String, Double> calculateAverages(
            List<MatchingStudentProfile> profiles) {

        Map<String, DoubleSummaryStatistics> statistics =
                new TreeMap<>();

        for (MatchingStudentProfile profile : profiles) {

            profile.knownScores().forEach(
                    (code, score) -> statistics
                            .computeIfAbsent(
                                    code,
                                    key -> new DoubleSummaryStatistics()
                            )
                            .accept(score)
            );
        }

        Map<String, Double> averages = new TreeMap<>();

        statistics.forEach(
                (code, values) ->
                        averages.put(code, values.getAverage())
        );

        return averages;
    }

    private static PlannedGroup evaluateGroup(
            List<MatchingStudentProfile> group,
            Map<String, Double> globalAverages) {

        List<String> studentNumbers =
                group.stream()
                        .map(MatchingStudentProfile::studentNumber)
                        .sorted()
                        .toList();

        Map<String, Double> groupAverages =
                calculateAverages(group);

        if (groupAverages.isEmpty()) {

            return new PlannedGroup(
                    studentNumbers,
                    null,
                    "Sem dados de competencias conhecidos. "
                    + "Nao e possivel calcular o equilibrio."
            );
        }

        double averageDifference =
                groupAverages.entrySet()
                        .stream()
                        .mapToDouble(entry ->
                                Math.abs(
                                        entry.getValue()
                                        - globalAverages.get(
                                                entry.getKey()
                                        )
                                )
                        )
                        .average()
                        .orElseThrow();

        double balanceScore =
                round(100.0 - averageDifference);

        double coverage =
                calculateCoverage(
                        group,
                        globalAverages.size()
                );

        String explanation = String.format(
                Locale.ROOT,
                "Equilibrio: %.2f/100. "
                + "Desvio medio: %.2f pontos. "
                + "Competencias comparadas: %d/%d. "
                + "Cobertura dos dados: %.2f%%.",
                balanceScore,
                averageDifference,
                groupAverages.size(),
                globalAverages.size(),
                coverage
        );

        return new PlannedGroup(
                studentNumbers,
                balanceScore,
                explanation
        );
    }

    private static double calculateCoverage(
            List<MatchingStudentProfile> group,
            int competencyCount) {

        long knownScores = group.stream()
                .mapToLong(profile ->
                        profile.knownScores().size()
                )
                .sum();

        double possibleScores =
                (double) group.size() * competencyCount;

        return possibleScores == 0
                ? 0.0
                : knownScores * 100.0 / possibleScores;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
