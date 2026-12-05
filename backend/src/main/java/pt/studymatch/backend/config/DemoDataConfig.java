
package pt.studymatch.backend.config;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

import pt.studymatch.backend.model.Competency;
import pt.studymatch.backend.model.CourseUnit;
import pt.studymatch.backend.model.DegreeCourse;
import pt.studymatch.backend.model.Student;
import pt.studymatch.backend.model.UserAccount;
import pt.studymatch.backend.repository.CompetencyRepository;
import pt.studymatch.backend.repository.CourseUnitRepository;
import pt.studymatch.backend.repository.DegreeCourseRepository;
import pt.studymatch.backend.repository.StudentRepository;
import pt.studymatch.backend.repository.UserAccountRepository;

@Configuration
@Profile("demo")
public class DemoDataConfig {

    @Bean
    CommandLineRunner demoData(
            DegreeCourseRepository courses,
            StudentRepository students,
            CourseUnitRepository courseUnits,
            CompetencyRepository competencies,
            UserAccountRepository userAccounts,
            PasswordEncoder passwordEncoder,
            Environment environment) {

        return args -> {

            String teacherCredential = requireCredential(
                    environment,
                    "STUDYMATCH_DEMO_TEACHER_PASSWORD");

            String firstStudentCredential = requireCredential(
                    environment,
                    "STUDYMATCH_DEMO_STUDENT1_PASSWORD");

            String secondStudentCredential = requireCredential(
                    environment,
                    "STUDYMATCH_DEMO_STUDENT2_PASSWORD");


            boolean resetCredentials = environment.getProperty(
                    "STUDYMATCH_DEMO_RESET_CREDENTIALS",
                    Boolean.class,
                    false);

            DegreeCourse course = courses.findByCodeIgnoreCase("EI")
                    .orElseGet(() -> courses.save(
                            new DegreeCourse(
                                    "EI",
                                    "Engenharia Informatica",
                                    180
                            )
                    ));

            Student s1 = students.findByStudentNumberIgnoreCase("2026001")
                    .orElseGet(() -> students.save(new Student(
                            "2026001",
                            "Estudante Exemplo",
                            "estudante1@example.org",
                            1,
                            course
                    )));

            Student s2 = students.findByStudentNumberIgnoreCase("2026002")
                    .orElseGet(() -> students.save(new Student(
                            "2026002",
                            "Maria Caloira (Cold Start)",
                            "maria2026002@example.org",
                            1,
                            course
                    )));

            // Criar ou atualizar as contas de demonstracao.
            ensureDemoAccount(
                    userAccounts,
                    passwordEncoder,
                    "professor",
                    teacherCredential,
                    "ROLE_TEACHER",
                    null,
                    resetCredentials);

            ensureDemoAccount(
                    userAccounts,
                    passwordEncoder,
                    "2026001",
                    firstStudentCredential,
                    "ROLE_STUDENT",
                    s1,
                    resetCredentials);

            ensureDemoAccount(
                    userAccounts,
                    passwordEncoder,
                    "2026002",
                    secondStudentCredential,
                    "ROLE_STUDENT",
                    s2,
                    resetCredentials);

            Competency programming = competencies.findByCode("PROGRAMMING")
                    .orElseGet(() -> competencies.save(
                            new Competency(
                                    "PROGRAMMING",
                                    "Programacao"
                            )
                    ));

            Competency databases = competencies.findByCode("DATABASES")
                    .orElseGet(() -> competencies.save(
                            new Competency(
                                    "DATABASES",
                                    "Bases de Dados"
                            )
                    ));

            Competency softwareEngineering = competencies
                    .findByCode("SOFTWARE_ENGINEERING")
                    .orElseGet(() -> competencies.save(
                            new Competency(
                                    "SOFTWARE_ENGINEERING",
                                    "Engenharia de Software"
                            )
                    ));

            CourseUnit prog = courseUnits.findByCode("PROG")
                    .orElseGet(() -> courseUnits.save(
                            new CourseUnit("PROG", "Programacao")
                    ));

            prog.setCompetency(programming);
            courseUnits.save(prog);

            CourseUnit bd = courseUnits.findByCode("BD")
                    .orElseGet(() -> courseUnits.save(
                            new CourseUnit("BD", "Bases de Dados")
                    ));

            bd.setCompetency(databases);
            courseUnits.save(bd);

            CourseUnit es = courseUnits.findByCode("ES")
                    .orElseGet(() -> courseUnits.save(
                            new CourseUnit("ES", "Engenharia de Software")
                    ));

            es.setCompetency(softwareEngineering);
            courseUnits.save(es);
        };
    }

   private String requireCredential(
        Environment environment,
        String variable) {

    String value = environment.getRequiredProperty(variable);

    if (value.isBlank()
            || value.length() < 8
            || value.getBytes(StandardCharsets.UTF_8).length > 72) {

        throw new IllegalStateException(
                "Credencial demo invalida: " + variable);
    }

    return value;
}

    private void ensureDemoAccount(
            UserAccountRepository userAccounts,
            PasswordEncoder passwordEncoder,
            String username,
            String credential,
            String role,
            Student student,
            boolean resetCredentials) {

        UserAccount existing = userAccounts
                .findByUsernameIgnoreCase(username)
                .orElse(null);

        if (existing == null) {

            userAccounts.save(new UserAccount(
                    username,
                    passwordEncoder.encode(credential),
                    role,
                    student
            ));

            return;
        }

        Long expectedStudentId =
                student == null ? null : student.getId();

        Long existingStudentId =
                existing.getStudent() == null
                        ? null
                        : existing.getStudent().getId();

        if (!role.equals(existing.getRole())
                || !Objects.equals(
                        expectedStudentId,
                        existingStudentId)) {

            throw new IllegalStateException(
                    "Conta demo existente com associacao invalida.");
        }

        if (resetCredentials) {

            existing.setPasswordHash(
                    passwordEncoder.encode(credential));

            userAccounts.save(existing);
        }
    }
}
