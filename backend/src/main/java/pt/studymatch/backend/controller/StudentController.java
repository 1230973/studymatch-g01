
package pt.studymatch.backend.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;

import pt.studymatch.backend.dto.CreateStudentRequest;
import pt.studymatch.backend.dto.StudentCreationResponse;
import pt.studymatch.backend.dto.StudentResponse;
import pt.studymatch.backend.dto.UpdateStudentRequest;
import pt.studymatch.backend.service.AccessControlService;
import pt.studymatch.backend.service.StudentService;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService service;
    private final AccessControlService accessControl;

    public StudentController(
            StudentService service,
            AccessControlService accessControl) {

        this.service = service;
        this.accessControl = accessControl;
    }

    @GetMapping
    public List<StudentResponse> list() {
        return service.list();
    }

    @GetMapping("/{studentNumber}")
    public StudentResponse find(
            @PathVariable String studentNumber) {

        accessControl.checkStudentAccess(studentNumber);

        return service.find(studentNumber);
    }

    @PostMapping
    public ResponseEntity<StudentCreationResponse> create(
            @Valid @RequestBody CreateStudentRequest request) {

        StudentCreationResponse student = service.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{studentNumber}")
                .buildAndExpand(student.studentNumber())
                .toUri();

        return ResponseEntity.created(location)
                .cacheControl(CacheControl.noStore())
                .body(student);
    }

    @PutMapping("/{studentNumber}")
    public StudentResponse update(
            @PathVariable String studentNumber,
            @Valid @RequestBody UpdateStudentRequest request) {

        return service.update(studentNumber, request);
    }
}
