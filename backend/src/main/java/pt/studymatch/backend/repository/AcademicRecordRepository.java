
package pt.studymatch.backend.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import pt.studymatch.backend.model.AcademicRecord;
import pt.studymatch.backend.model.CourseUnit;
import pt.studymatch.backend.model.Student;

public interface AcademicRecordRepository
        extends JpaRepository<AcademicRecord, Long> {

    List<AcademicRecord> findByStudentOrderByIdAsc(
            Student student
    );

    boolean existsByStudentAndCourseUnitAndAcademicYear(
            Student student,
            CourseUnit courseUnit,
            String academicYear
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AcademicRecord>
            findByIdAndStudent_StudentNumberIgnoreCase(
                    Long id,
                    String studentNumber
            );
}
