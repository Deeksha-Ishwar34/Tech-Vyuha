package com.smartdigitalnoc.auth;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.core.annotation.Order;

@Component
@Profile("h2")
@Order(1)
public class DemoStudentSeeder implements CommandLineRunner {
    public static final String DEMO_EMAIL = "student@university.edu";
    public static final String DEMO_PASSWORD = "student123";

    private final StudentAccountRepository students;
    private final NocApplicationRepository applications;
    private final PasswordEncoder passwordEncoder;

    public DemoStudentSeeder(
            StudentAccountRepository students,
            NocApplicationRepository applications,
            PasswordEncoder passwordEncoder) {
        this.students = students;
        this.applications = applications;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        StudentAccount student = students.findByEmailIgnoreCase(DEMO_EMAIL).orElseGet(() ->
                students.save(new StudentAccount(
                        "Deeksha",
                        DEMO_EMAIL,
                        passwordEncoder.encode(DEMO_PASSWORD),
                        "Computer Engineering",
                        4)));

        if (applications.countByStudent_Id(student.getId()) == 0) {
            NocApplication internship = applications.save(new NocApplication(
                    "NOC-2025-011", student, "Internship (TechSoft Pvt. Ltd.)",
                    LocalDate.of(2025, 12, 10), LocalDate.of(2026, 3, 10), NocApplicationStatus.APPROVED,
                    "1CE23CS001", "Computer Engineering", "7", "A", NocType.INTERNSHIP,
                    null, null, true, LocalDateTime.of(2025, 12, 10, 10, 0)));
            internship.issueCertificate("Prof. Meera K, ISE", LocalDateTime.of(2025, 12, 10, 10, 0));
            applications.save(internship);
            applications.save(new NocApplication(
                    "NOC-2025-012", student, "National Competition",
                    LocalDate.of(2025, 12, 8), LocalDate.of(2025, 12, 15), NocApplicationStatus.PENDING,
                    "1CE23CS001", "Computer Engineering", "7", "A", NocType.HACKATHON,
                    null, null, true, LocalDateTime.of(2025, 12, 8, 10, 0)));
            NocApplication higherStudies = applications.save(new NocApplication(
                    "NOC-2025-013", student, "Higher Studies Admissions",
                    LocalDate.of(2025, 12, 1), LocalDate.of(2026, 2, 1), NocApplicationStatus.APPROVED,
                    "1CE23CS001", "Computer Engineering", "7", "A", NocType.HIGHER_STUDIES,
                    null, null, true, LocalDateTime.of(2025, 12, 1, 10, 0)));
            higherStudies.issueCertificate("Prof. Meera K, ISE", LocalDateTime.of(2025, 12, 1, 10, 0));
            applications.save(higherStudies);
        }
    }
}
