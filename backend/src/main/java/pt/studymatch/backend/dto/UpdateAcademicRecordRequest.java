
package pt.studymatch.backend.dto;

import java.math.BigDecimal;

public record UpdateAcademicRecordRequest(
        BigDecimal grade,
        Integer semester,
        BigDecimal expectedGrade,
        Integer expectedSemester
) {
}
