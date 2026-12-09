package com.smartdigitalnoc.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyAccountRepository extends JpaRepository<FacultyAccount, Long> {
    Optional<FacultyAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
