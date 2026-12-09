package com.smartdigitalnoc.auth;

import java.time.format.DateTimeFormatter;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/verify")
public class NocVerificationController {
    private final NocApplicationRepository applications;

    public NocVerificationController(NocApplicationRepository applications) {
        this.applications = applications;
    }

    @GetMapping
    public Map<String, Object> verify(@RequestParam(defaultValue = "") String nocId) {
        String id = nocId.trim();
        if (id.isEmpty()) return invalid();
        return applications.findByCertificateIdIgnoreCase(id)
                .filter(app -> app.getStatus() == NocApplicationStatus.APPROVED && app.getIssuedAt() != null)
                .<Map<String, Object>>map(app -> Map.ofEntries(
                        Map.entry("valid", true),
                        Map.entry("certificateId", app.getCertificateId()),
                        Map.entry("student", app.getStudent().getFullName()),
                        Map.entry("usn", app.getUsn() == null ? "Not recorded" : app.getUsn()),
                        Map.entry("nocType", app.getNocType() == null ? "No Objection Certificate" : app.getNocType().getLabel()),
                        Map.entry("purpose", app.getPurpose()),
                        Map.entry("fromDate", app.getFromDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))),
                        Map.entry("toDate", app.getToDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))),
                        Map.entry("approvedBy", app.getApprovedBy() == null ? "College Approval Desk" : app.getApprovedBy()),
                        Map.entry("issuedOn", app.getIssuedAt().toLocalDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy")))))
                .orElseGet(this::invalid);
    }

    private Map<String, Object> invalid() {
        return Map.of("valid", false, "message", "This NOC ID is invalid or could not be found in college records.");
    }
}
