package pt.studymatch.backend.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

@Service
public class MatchingService {

    private final MatchingProfileReader profileReader;

    public MatchingService(
            MatchingProfileReader profileReader) {

        this.profileReader = profileReader;
    }

    public List<List<MatchingStudentProfile>> distribute(
            List<String> studentNumbers) {

        if (studentNumbers == null) {
            throw new IllegalArgumentException(
                    "A lista de estudantes nao pode ser nula."
            );
        }

        List<Integer> groupSizes =
                GroupSizeCalculator.calculate(
                        studentNumbers.size()
                );

        List<MatchingStudentProfile> profiles =
                profileReader.readProfiles(studentNumbers);

        Map<String, Double> globalAverages =
                calculateGlobalAverages(profiles);

        List<MatchingStudentProfile> orderedProfiles =
                orderProfiles(profiles);

        List<GroupDraft> groups =
                createGroups(groupSizes);

        for (MatchingStudentProfile profile :
                orderedProfiles) {

            GroupDraft selectedGroup =
                    selectGroup(
                            groups,
                            profile,
                            globalAverages
                    );

            selectedGroup.add(profile, globalAverages);
        }

        return groups.stream()
                .map(group -> List.copyOf(group.members))
                .toList();
    }

    private Map<String, Double> calculateGlobalAverages(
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

    private List<MatchingStudentProfile> orderProfiles(
            List<MatchingStudentProfile> profiles) {

        return profiles.stream()
                .sorted(
                        Comparator.comparingDouble(
                                (MatchingStudentProfile profile) ->
                                        profile.averageScore()
                                                .orElse(
                                                        Double.NEGATIVE_INFINITY
                                                )
                        )
                        .reversed()
                        .thenComparing(
                                MatchingStudentProfile::studentNumber
                        )
                )
                .toList();
    }

    private List<GroupDraft> createGroups(
            List<Integer> groupSizes) {

        List<GroupDraft> groups = new ArrayList<>();

        for (int i = 0; i < groupSizes.size(); i++) {

            groups.add(
                    new GroupDraft(i, groupSizes.get(i))
            );
        }

        return groups;
    }

    private GroupDraft selectGroup(
            List<GroupDraft> groups,
            MatchingStudentProfile profile,
            Map<String, Double> globalAverages) {

        return groups.stream()
                .filter(group -> !group.isFull())
                .min(
                        Comparator.comparingDouble(
                                GroupDraft::fillRatio
                        )
                        .thenComparingDouble(
                                group -> group.placementCost(
                                        profile,
                                        globalAverages
                                )
                        )
                        .thenComparingInt(
                                group -> group.index
                        )
                )
                .orElseThrow(
                        () -> new IllegalStateException(
                                "Nao existe um grupo disponivel."
                        )
                );
    }

    private static final class GroupDraft {

        private final int index;
        private final int capacity;

        private final List<MatchingStudentProfile> members =
                new ArrayList<>();

        private final Map<String, Double> deviations =
                new TreeMap<>();

        private GroupDraft(int index, int capacity) {

            this.index = index;
            this.capacity = capacity;
        }

        private boolean isFull() {
            return members.size() >= capacity;
        }

        private double fillRatio() {
            return (double) members.size() / capacity;
        }

        private double placementCost(
                MatchingStudentProfile profile,
                Map<String, Double> globalAverages) {

            double cost = 0.0;

            for (Map.Entry<String, Double> competency :
                    profile.knownScores().entrySet()) {

                String code = competency.getKey();

                double oldDeviation =
                        deviations.getOrDefault(code, 0.0);

                double studentDeviation =
                        competency.getValue()
                        - globalAverages.get(code);

                double newDeviation =
                        oldDeviation + studentDeviation;

                double before = oldDeviation / capacity;
                double after = newDeviation / capacity;

                cost += after * after - before * before;
            }

            return cost;
        }

        private void add(
                MatchingStudentProfile profile,
                Map<String, Double> globalAverages) {

            members.add(profile);

            profile.knownScores().forEach(
                    (code, score) -> {

                        double deviation =
                                score - globalAverages.get(code);

                        deviations.merge(
                                code,
                                deviation,
                                Double::sum
                        );
                    }
            );
        }
    }
}
