package pt.studymatch.backend.service;

import java.util.ArrayList;
import java.util.List;

public final class GroupSizeCalculator {

    private GroupSizeCalculator() {
    }

    public static List<Integer> calculate(int studentCount) {

        if (studentCount < 4) {
            throw new IllegalArgumentException(
                    "Sao necessarios pelo menos 4 estudantes."
            );
        }

        int groupCount = studentCount / 5;

        if (studentCount % 5 != 0) {
            groupCount++;
        }

        long groupsOfFour = 5L * groupCount - studentCount;

        if (groupsOfFour > groupCount) {
            throw new IllegalArgumentException(
                    "Nao e possivel distribuir "
                    + studentCount
                    + " estudantes por grupos de 4 ou 5."
            );
        }

        int groupsOfFive = groupCount - (int) groupsOfFour;

        List<Integer> groupSizes = new ArrayList<>();

        for (int i = 0; i < groupsOfFive; i++) {
            groupSizes.add(5);
        }

        for (int i = 0; i < groupsOfFour; i++) {
            groupSizes.add(4);
        }

        return List.copyOf(groupSizes);
    }
}
