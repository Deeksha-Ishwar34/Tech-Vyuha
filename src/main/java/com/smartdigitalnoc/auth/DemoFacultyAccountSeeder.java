package com.smartdigitalnoc.auth;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("h2")
@Order(2)
public class DemoFacultyAccountSeeder implements CommandLineRunner {
    public static final String DEMO_EMAIL = "faculty@university.edu";
    public static final String DEMO_PASSWORD = "password123";

    private final FacultyAccountRepository faculty;
    private final StudentAccountRepository students;
    private final NocApplicationRepository applications;
    private final PasswordEncoder passwordEncoder;

    public DemoFacultyAccountSeeder(FacultyAccountRepository faculty, StudentAccountRepository students,
            NocApplicationRepository applications, PasswordEncoder passwordEncoder) {
        this.faculty = faculty;
        this.students = students;
        this.applications = applications;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!faculty.existsByEmailIgnoreCase(DEMO_EMAIL)) {
            faculty.save(new FacultyAccount("Dr. Meera Nair", DEMO_EMAIL, passwordEncoder.encode(DEMO_PASSWORD)));
        }
        if (applications.count() >= 29) return;
        StudentAccount aarav = student("Aarav Mehta", "aarav.mehta@university.edu", "Computer Science", 6);
        applications.save(new NocApplication("NOC-2025-014", aarav, "Internship (TechSoft Pvt. Ltd.)",
                LocalDate.of(2025, 12, 12), LocalDate.of(2026, 2, 12), NocApplicationStatus.PENDING,
                "1MS22CS014", "Computer Science", "6", "A", NocType.INTERNSHIP, null, null, true));
        for (int i = 0; i < 22; i++) {
            StudentAccount student = student("Approved Student " + (i + 1), "approved" + (i + 1) + "@university.edu", "Computer Science", 6);
            String number = String.format("NOC-2025-%03d", 100 + i);
            applications.save(new NocApplication(number, student, "Higher Studies Admissions",
                    LocalDate.of(2025, 11, 1), LocalDate.of(2026, 1, 1), NocApplicationStatus.APPROVED,
                    "1MS22CS" + String.format("%03d", 100 + i), "Computer Science", "6", "A", NocType.HIGHER_STUDIES,
                    null, null, true));
        }
        for (int i = 0; i < 3; i++) {
            StudentAccount student = student("Applicant " + (i + 1), "rejected" + (i + 1) + "@university.edu", "Computer Science", 6);
            String number = String.format("NOC-2025-%03d", 130 + i);
            applications.save(new NocApplication(number, student, "Industrial Visit",
                    LocalDate.of(2025, 10, 1), LocalDate.of(2025, 10, 2), NocApplicationStatus.REJECTED,
                    "1MS22CS" + String.format("%03d", 130 + i), "Computer Science", "6", "B", NocType.INDUSTRIAL_VISIT,
                    null, null, true));
        }
    }

    private StudentAccount student(String name, String email, String department, int year) {
        return students.findByEmailIgnoreCase(email).orElseGet(() -> students.save(
                new StudentAccount(name, email, passwordEncoder.encode("student123"), department, year)));
    }
}
