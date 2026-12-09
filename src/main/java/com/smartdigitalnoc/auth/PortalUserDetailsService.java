package com.smartdigitalnoc.auth;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class PortalUserDetailsService implements UserDetailsService {
    private final StudentAccountRepository students;
    private final FacultyAccountRepository faculty;

    public PortalUserDetailsService(StudentAccountRepository students, FacultyAccountRepository faculty) {
        this.students = students;
        this.faculty = faculty;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var student = students.findByEmailIgnoreCase(email);
        if (student.isPresent()) {
            StudentAccount account = student.get();
            return User.withUsername(account.getEmail())
                    .password(account.getPasswordHash())
                    .roles("STUDENT")
                    .build();
        }

        FacultyAccount account = faculty.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Portal account not found"));
        return User.withUsername(account.getEmail())
                .password(account.getPasswordHash())
                .roles("FACULTY")
                .build();
    }
}
