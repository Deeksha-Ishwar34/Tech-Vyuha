package com.smartdigitalnoc.auth;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/faculty")
public class FacultyDashboardController {
    private final NocApplicationRepository applications;
    private final FacultyAccountRepository faculty;

    public FacultyDashboardController(NocApplicationRepository applications, FacultyAccountRepository faculty) {
        this.applications = applications;
        this.faculty = faculty;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Authentication authentication) {
        FacultyAccount account = account(authentication);
        List<NocApplication> all = applications.findAllByOrderByAppliedAtDesc();
        long pending = all.stream().filter(app -> app.getStatus() == NocApplicationStatus.PENDING).count();
        long approved = all.stream().filter(app -> app.getStatus() == NocApplicationStatus.APPROVED).count();
        long rejected = all.stream().filter(app -> app.getStatus() == NocApplicationStatus.REJECTED).count();
        return Map.of("faculty", Map.of("name", account.getFullName(), "email", account.getEmail(),
                        "department", "Computer Science Department"),
                "pending", pending, "approved", approved, "rejected", rejected,
                "applications", all.stream().map(this::row).toList());
    }

    @GetMapping("/applications/{id}")
    public Map<String, Object> detail(@PathVariable Long id, Authentication authentication) {
        account(authentication);
        NocApplication app = application(id);
        Map<String, Object> details = new java.util.HashMap<>(row(app));
        details.put("studentName", app.getStudent().getFullName());
        details.put("studentEmail", app.getStudent().getEmail());
        details.put("declarationAccepted", app.isDeclarationAccepted());
        details.put("reviewNote", app.getReviewNote() == null ? "" : app.getReviewNote());
        details.put("supportingDocumentUrl", app.getSupportingDocument() == null ? "" : "/api/faculty/applications/" + id + "/supporting-document");
        return details;
    }

    @GetMapping(value = "/applications/{id}/supporting-document", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> supportingDocument(@PathVariable Long id, Authentication authentication) {
        account(authentication);
        NocApplication app = application(id);
        if (app.getSupportingDocument() == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No supporting document was uploaded.");
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + app.getSupportingDocumentName() + "\"")
                .body(app.getSupportingDocument());
    }

    @PostMapping("/applications/{id}/decision")
    public ResponseEntity<?> decide(@PathVariable Long id, @Valid @RequestBody DecisionRequest request, Authentication authentication) {
        FacultyAccount reviewer = account(authentication);
        NocApplication app = application(id);
        if (app.getStatus() != NocApplicationStatus.PENDING) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "This application has already been reviewed."));
        }
        if ("APPROVED".equalsIgnoreCase(request.decision())) {
            app.approve(reviewer.getFullName());
            app.setReviewNote(null);
        } else if ("REJECTED".equalsIgnoreCase(request.decision())) {
            if (request.feedback() == null || request.feedback().isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Provide feedback before rejecting this application."));
            }
            app.setStatus(NocApplicationStatus.REJECTED);
            app.setReviewNote(request.feedback().trim());
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Choose approve or reject."));
        }
        applications.save(app);
        return ResponseEntity.ok(row(app));
    }

    private FacultyAccount account(Authentication authentication) {
        return faculty.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private NocApplication application(Long id) {
        return applications.findApplicationWithStudentById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Map<String, Object> row(NocApplication app) {
        return Map.ofEntries(
                Map.entry("id", app.getId()), Map.entry("applicationNumber", app.getApplicationNumber()),
                Map.entry("student", app.getStudent().getFullName()), Map.entry("studentName", app.getStudent().getFullName()),
                Map.entry("purpose", app.getPurpose()), Map.entry("type", app.getNocType() == null ? inferType(app.getPurpose()) : app.getNocType().getLabel()),
                Map.entry("appliedAt", app.getAppliedAt().toLocalDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))),
                Map.entry("status", app.getStatus().name()), Map.entry("usn", app.getUsn() == null ? "—" : app.getUsn()),
                Map.entry("department", app.getDepartment() == null ? "—" : app.getDepartment()),
                Map.entry("semester", app.getSemester() == null ? "—" : app.getSemester()),
                Map.entry("section", app.getSection() == null ? "—" : app.getSection()),
                Map.entry("fromDate", app.getFromDate().toString()), Map.entry("toDate", app.getToDate().toString()),
                Map.entry("hasSupportingDocument", app.getSupportingDocument() != null),
                Map.entry("certificateId", app.getCertificateId() == null ? "" : app.getCertificateId()));
    }

    private String inferType(String purpose) {
        String value = purpose.toLowerCase();
        if (value.contains("intern")) return "Internship";
        if (value.contains("visit")) return "Industrial Visit";
        if (value.contains("study") || value.contains("admission")) return "Higher Studies";
        if (value.contains("hackathon") || value.contains("competition")) return "Hackathon";
        return "Other";
    }

    public record DecisionRequest(@NotBlank String decision, @Size(max = 500) String feedback) { }
}
