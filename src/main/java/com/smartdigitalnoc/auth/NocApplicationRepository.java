package com.smartdigitalnoc.auth;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface NocApplicationRepository extends JpaRepository<NocApplication, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "student")
    List<NocApplication> findAllByOrderByAppliedAtDesc();

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "student")
    Optional<NocApplication> findApplicationWithStudentById(Long id);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "student")
    Optional<NocApplication> findByCertificateIdIgnoreCase(String certificateId);

    List<NocApplication> findByStudent_IdOrderByAppliedAtDesc(Long studentId);
    @EntityGraph(attributePaths = "student")
    Optional<NocApplication> findByIdAndStudent_Id(Long id, Long studentId);
    long countByStudent_Id(Long studentId);
    boolean existsByApplicationNumber(String applicationNumber);
}
