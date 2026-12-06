
package pt.studymatch.backend.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pt.studymatch.backend.dto.AcademicRecordResponse;
import pt.studymatch.backend.dto.CreateAcademicRecordRequest;
import pt.studymatch.backend.dto.UpdateAcademicRecordRequest;

import pt.studymatch.backend.exception.DuplicateResourceException;
import pt.studymatch.backend.exception.ResourceNotFoundException;

import pt.studymatch.backend.model.AcademicRecord;
import pt.studymatch.backend.model.CourseUnit;
import pt.studymatch.backend.model.Student;

import pt.studymatch.backend.repository.AcademicRecordRepository;
import pt.studymatch.backend.repository.CourseUnitRepository;
import pt.studymatch.backend.repository.StudentRepository;

@Service
public class AcademicRecordService {

    private final AcademicRecordRepository academicRecords;
    private final StudentRepository students;
    private final CourseUnitRepository courseUnits;

    public AcademicRecordService(
            AcademicRecordRepository academicRecords,
            StudentRepository students,
            CourseUnitRepository courseUnits) {

        this.academicRecords = academicRecords;
        this.students = students;
        this.courseUnits = courseUnits;
    }

    @Transactional(readOnly = true)
    public List<AcademicRecordResponse> getHistory(
            String studentNumber) {

        Student student = students
                .findByStudentNumberIgnoreCase(studentNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Estudante nao encontrado."
                        ));

        return academicRecords
                .findByStudentOrderByIdAsc(student)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AcademicRecordResponse create(
            String studentNumber,
            CreateAcademicRecordRequest request) {

        if (request == null
                || request.courseUnitCode() == null
                || request.courseUnitCode().isBlank()
                || request.academicYear() == null
                || request.academicYear().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Preenche todos os campos."
            );
        }

        validateGradeAndSemester(
                request.grade(),
                request.semester()
        );

        String academicYear =
                request.academicYear().trim();

        if (!academicYear.matches("\\d{4}/\\d{4}")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O ano letivo deve ter o formato 2025/2026."
            );
        }

        Student student = students
                .findByStudentNumberIgnoreCase(studentNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Estudante nao encontrado."
                        ));

        String code = request.courseUnitCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        CourseUnit courseUnit = courseUnits
                .findByCode(code)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Unidade curricular nao encontrada."
                        ));

        if (academicRecords
                .existsByStudentAndCourseUnitAndAcademicYear(
                        student,
                        courseUnit,
                        academicYear
                )) {

            throw new DuplicateResourceException(
                    "O estudante ja possui uma classificacao "
                    + "nesta unidade curricular e ano letivo."
            );
        }

        AcademicRecord academicRecord =
                new AcademicRecord(
                        student,
                        courseUnit,
                        request.grade(),
                        academicYear,
                        request.semester()
                );

        return toResponse(
                academicRecords.save(academicRecord)
        );
    }

    @Transactional
    public AcademicRecordResponse update(
            String studentNumber,
            Long recordId,
            UpdateAcademicRecordRequest request) {

        if (request == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Preenche todos os campos."
            );
        }

        validateGradeAndSemester(
                request.grade(),
                request.semester()
        );

        validateGradeAndSemester(
                request.expectedGrade(),
                request.expectedSemester()
        );

        AcademicRecord existing = academicRecords
                .findByIdAndStudent_StudentNumberIgnoreCase(
                        recordId,
                        studentNumber
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Classificacao nao encontrada."
                        ));

        if (existing.getGrade()
                .compareTo(request.expectedGrade()) != 0
                || !existing.getSemester()
                        .equals(request.expectedSemester())) {

            throw new DuplicateResourceException(
                    "A classificacao foi alterada entretanto. "
                    + "Atualiza o historico antes de tentar novamente."
            );
        }

        existing.setGrade(request.grade());
        existing.setSemester(request.semester());

        return toResponse(
                academicRecords.save(existing)
        );
    }

    private void validateGradeAndSemester(
            BigDecimal grade,
            Integer semester) {

        if (grade == null || semester == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Preenche todos os campos."
            );
        }

        if (grade.compareTo(BigDecimal.ZERO) < 0
                || grade.compareTo(
                        new BigDecimal("20")) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A nota deve estar entre 0 e 20."
            );
        }

        if (semester < 1 || semester > 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O semestre deve ser 1 ou 2."
            );
        }
    }

    private AcademicRecordResponse toResponse(
            AcademicRecord academicRecord) {

        return new AcademicRecordResponse(
                academicRecord.getId(),
                academicRecord.getCourseUnit().getCode(),
                academicRecord.getCourseUnit().getName(),
                academicRecord.getGrade(),
                academicRecord.getAcademicYear(),
                academicRecord.getSemester()
        );
    }
}
