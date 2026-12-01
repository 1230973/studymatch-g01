
package pt.studymatch.backend.dto;

public record StudentCreationResponse(
        String studentNumber,
        String name,
        String institutionalEmail,
        Integer enrolledYear,
        String degreeCourseCode,
        String degreeCourseName,
        String initialPassword
) {

    @Override
    public String toString() {
        return "StudentCreationResponse[studentNumber="
                + studentNumber + "]";
    }
}
