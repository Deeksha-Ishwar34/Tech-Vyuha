package com.smartdigitalnoc.auth;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "noc_applications", uniqueConstraints = @UniqueConstraint(
        name = "uk_noc_applications_number", columnNames = "application_number"))
public class NocApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_number", nullable = false, length = 32)
    private String applicationNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentAccount student;

    @Column(nullable = false, length = 500)
    private String purpose;

    @Column(name = "usn", length = 30)
    private String usn;

    @Column(name = "department", length = 120)
    private String department;

    @Column(name = "semester", length = 30)
    private String semester;

    @Column(name = "section", length = 20)
    private String section;

    @Enumerated(EnumType.STRING)
    @Column(name = "noc_type", length = 40)
    private NocType nocType;

    @Lob
    @Column(name = "supporting_document")
    private byte[] supportingDocument;

    @Column(name = "supporting_document_name", length = 255)
    private String supportingDocumentName;

    @Column(nullable = false)
    private boolean declarationAccepted;

    @Column(name = "review_note", length = 500)
    private String reviewNote;

    @Column(name = "certificate_id", unique = true, length = 40)
    private String certificateId;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "issued_at")
    private LocalDateTime issuedAt;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NocApplicationStatus status;

    protected NocApplication() {
    }

    public NocApplication(
            String applicationNumber,
            StudentAccount student,
            String purpose,
            LocalDate fromDate,
            LocalDate toDate,
            NocApplicationStatus status) {
        this.applicationNumber = applicationNumber;
        this.student = student;
        this.purpose = purpose;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.status = status;
    }

    public NocApplication(String applicationNumber, StudentAccount student, String purpose,
            LocalDate fromDate, LocalDate toDate, NocApplicationStatus status,
            String usn, String department, String semester, String section, NocType nocType,
            byte[] supportingDocument, String supportingDocumentName, boolean declarationAccepted) {
        this(applicationNumber, student, purpose, fromDate, toDate, status);
        this.usn = usn;
        this.department = department;
        this.semester = semester;
        this.section = section;
        this.nocType = nocType;
        this.supportingDocument = supportingDocument;
        this.supportingDocumentName = supportingDocumentName;
        this.declarationAccepted = declarationAccepted;
    }

    public NocApplication(String applicationNumber, StudentAccount student, String purpose,
            LocalDate fromDate, LocalDate toDate, NocApplicationStatus status,
            String usn, String department, String semester, String section, NocType nocType,
            byte[] supportingDocument, String supportingDocumentName, boolean declarationAccepted,
            LocalDateTime appliedAt) {
        this(applicationNumber, student, purpose, fromDate, toDate, status, usn, department, semester, section,
                nocType, supportingDocument, supportingDocumentName, declarationAccepted);
        this.appliedAt = appliedAt;
    }

    public NocApplication(
            String applicationNumber,
            StudentAccount student,
            String purpose,
            LocalDate fromDate,
            LocalDate toDate,
            NocApplicationStatus status,
            LocalDateTime appliedAt) {
        this(applicationNumber, student, purpose, fromDate, toDate, status);
        this.appliedAt = appliedAt;
    }

    @PrePersist
    void setAppliedAt() {
        if (appliedAt == null) {
            appliedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getApplicationNumber() { return applicationNumber; }
    public StudentAccount getStudent() { return student; }
    public String getPurpose() { return purpose; }
    public LocalDate getFromDate() { return fromDate; }
    public LocalDate getToDate() { return toDate; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public NocApplicationStatus getStatus() { return status; }
    public String getUsn() { return usn; }
    public String getDepartment() { return department; }
    public String getSemester() { return semester; }
    public String getSection() { return section; }
    public NocType getNocType() { return nocType; }
    public byte[] getSupportingDocument() { return supportingDocument; }
    public String getSupportingDocumentName() { return supportingDocumentName; }
    public boolean isDeclarationAccepted() { return declarationAccepted; }
    public void setStatus(NocApplicationStatus status) { this.status = status; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
    public String getCertificateId() { return certificateId; }
    public String getApprovedBy() { return approvedBy; }
    public LocalDateTime getIssuedAt() { return issuedAt; }

    public void issueCertificate(String approver, LocalDateTime issueTime) {
        if (certificateId == null && id != null) {
            LocalDateTime issued = issueTime == null ? LocalDateTime.now() : issueTime;
            certificateId = String.format("NOC-%d-%04d", issued.getYear(), id);
            issuedAt = issued;
        }
        if (approvedBy == null || approvedBy.isBlank()) approvedBy = approver;
    }

    public void approve(String approver) {
        setStatus(NocApplicationStatus.APPROVED);
        issueCertificate(approver, LocalDateTime.now());
    }
}
