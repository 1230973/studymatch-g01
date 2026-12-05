package pt.studymatch.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import pt.studymatch.backend.service.GroupSizeCalculator;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GroupSizeCalculatorTest {

    @Test
    void shouldCreateOneGroupOfFour() {
        assertEquals(
                List.of(4),
                GroupSizeCalculator.calculate(4)
        );
    }

    @Test
    void shouldCreateOneGroupOfFive() {
        assertEquals(
                List.of(5),
                GroupSizeCalculator.calculate(5)
        );
    }

    @Test
    void shouldCreateTwoGroupsOfFour() {
        assertEquals(
                List.of(4, 4),
                GroupSizeCalculator.calculate(8)
        );
    }

    @Test
    void shouldCreateGroupsOfFiveAndFour() {
        assertEquals(
                List.of(5, 4),
                GroupSizeCalculator.calculate(9)
        );
    }

    @Test
    void shouldCreateTwoGroupsOfFive() {
        assertEquals(
                List.of(5, 5),
                GroupSizeCalculator.calculate(10)
        );
    }

    @Test
    void shouldCreateThreeGroupsOfFour() {
        assertEquals(
                List.of(4, 4, 4),
                GroupSizeCalculator.calculate(12)
        );
    }

    @Test
    void shouldDistributeTwentyThreeStudents() {
        assertEquals(
                List.of(5, 5, 5, 4, 4),
                GroupSizeCalculator.calculate(23)
        );
    }

    @Test
    void shouldPreferMinimumNumberOfGroups() {
        assertEquals(
                List.of(5, 5, 5, 5),
                GroupSizeCalculator.calculate(20)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1, 2, 3, 6, 7, 11})
    void shouldRejectImpossibleDistributions(int studentCount) {
        assertThrows(
                IllegalArgumentException.class,
                () -> GroupSizeCalculator.calculate(studentCount)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 5, 8, 9, 10, 12, 13, 17, 23, 50, 100})
    void shouldDistributeAllStudents(int studentCount) {

        List<Integer> groups =
                GroupSizeCalculator.calculate(studentCount);

        int totalStudents = groups.stream()
                .mapToInt(Integer::intValue)
                .sum();

        assertEquals(studentCount, totalStudents);

        assertTrue(
                groups.stream()
                        .allMatch(size -> size == 4 || size == 5)
        );
    }
}
