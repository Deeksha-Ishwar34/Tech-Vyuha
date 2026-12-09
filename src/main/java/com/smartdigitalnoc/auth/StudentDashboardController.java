package com.smartdigitalnoc.auth;

import java.awt.image.BufferedImage;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.Element;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletRequest;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

@RestController
@RequestMapping("/api/student")
public class StudentDashboardController {
    private final StudentAccountRepository students;
    private final NocApplicationRepository applications;

    public StudentDashboardController(StudentAccountRepository students, NocApplicationRepository applications) {
        this.students = students;
        this.applications = applications;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Authentication auth) {
        StudentAccount student = student(auth);
        List<NocApplication> rows = applications.findByStudent_IdOrderByAppliedAtDesc(student.getId());
        long approved = rows.stream().filter(a -> a.getStatus() == NocApplicationStatus.APPROVED).count();
        long pending = rows.stream().filter(a -> a.getStatus() == NocApplicationStatus.PENDING).count();
        return Map.of("student", Map.of("name", student.getFullName(), "email", student.getEmail(),
                        "department", student.getDepartment() == null ? "" : student.getDepartment(),
                        "yearOfStudy", student.getYearOfStudy() == null ? "" : student.getYearOfStudy()),
                "total", rows.size(), "approved", approved, "pending", pending,
                "applications", rows.stream().map(this::view).toList());
    }

    @PostMapping("/applications")
    public ResponseEntity<?> apply(
            @RequestParam @NotBlank @Size(max = 30) String usn,
            @RequestParam @NotBlank @Size(max = 120) String department,
            @RequestParam @NotBlank @Size(max = 30) String semester,
            @RequestParam @NotBlank @Size(max = 20) String section,
            @RequestParam @NotBlank @Size(max = 500) String purpose,
            @RequestParam NocType nocType,
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam boolean declarationAccepted,
            @RequestParam MultipartFile supportingDocument,
            Authentication auth) throws java.io.IOException {
        if (fromDate.isAfter(toDate)) {
            return ResponseEntity.badRequest().body(Map.of("error", "The end date must be on or after the start date."));
        }
        if (usn.isBlank() || department.isBlank() || semester.isBlank() || section.isBlank() || purpose.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Complete all student and application details."));
        }
        if (!declarationAccepted) return ResponseEntity.badRequest().body(Map.of("error", "Please accept the declaration before submitting."));
        if (supportingDocument.isEmpty() || supportingDocument.getSize() > 10 * 1024 * 1024
                || supportingDocument.getOriginalFilename() == null
                || !supportingDocument.getOriginalFilename().toLowerCase().endsWith(".pdf")
                || !hasPdfSignature(supportingDocument.getBytes())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Upload a valid PDF supporting document up to 10 MB."));
        }
        StudentAccount student = student(auth);
        String documentName = supportingDocument.getOriginalFilename().replaceAll("[^A-Za-z0-9._-]", "_");
        if (documentName.length() > 200) documentName = documentName.substring(documentName.length() - 200);
        long sequence = applications.count() + 1;
        String number;
        do {
            number = "NOC-" + LocalDate.now().getYear() + "-" + String.format("%03d", sequence++);
        } while (applications.existsByApplicationNumber(number));
        NocApplication application = applications.save(new NocApplication(number, student,
                purpose.trim(), fromDate, toDate, NocApplicationStatus.PENDING,
                usn.trim(), department.trim(), semester.trim(), section.trim(), nocType,
                supportingDocument.getBytes(), documentName, true));
        return ResponseEntity.status(HttpStatus.CREATED).body(view(application));
    }

    private boolean hasPdfSignature(byte[] bytes) {
        return bytes.length >= 5 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
    }

    @GetMapping(value = "/applications/{id}/supporting-document", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> supportingDocument(@PathVariable Long id, Authentication auth) {
        NocApplication application = owned(id, auth);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + application.getSupportingDocumentName() + "\"")
                .contentType(MediaType.APPLICATION_PDF).body(application.getSupportingDocument());
    }

    @GetMapping("/applications/{id}")
    public Map<String, Object> application(@PathVariable Long id, Authentication auth) {
        return view(owned(id, auth));
    }

    @GetMapping(value = "/applications/{id}/certificate", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> certificate(@PathVariable Long id, Authentication auth, HttpServletRequest request) throws Exception {
        NocApplication application = owned(id, auth);
        if (application.getStatus() != NocApplicationStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The certificate is available after approval.");
        }
        application.issueCertificate(application.getApprovedBy() == null ? "College Approval Desk" : application.getApprovedBy(),
                application.getIssuedAt() == null ? LocalDateTime.now() : application.getIssuedAt());
        applications.save(application);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(org.openpdf.text.PageSize.A4.rotate(), 42, 42, 38, 36);
        PdfWriter writer = PdfWriter.getInstance(document, out);
        document.open();
        drawCertificateFrame(writer, document);
        PdfContentByte canvas = writer.getDirectContent();
        float pageWidth = document.getPageSize().getWidth();
        float pageHeight = document.getPageSize().getHeight();
        Color navy = new Color(18, 42, 83);
        Color body = new Color(34, 43, 60);
        String type = application.getNocType() == null ? "No Objection Certificate" : application.getNocType().getLabel();
        String usn = application.getUsn() == null || application.getUsn().isBlank() ? "USN not recorded" : application.getUsn();
        String name = application.getStudent().getFullName();
        addCertificateText(canvas, "No Objection Certificate", 235, pageHeight - 117, pageWidth - 165, pageHeight - 74,
                FontFactory.getFont(FontFactory.TIMES_BOLD, 28, navy), Element.ALIGN_CENTER);
        addCertificateText(canvas, "This is to certify that", 235, 379, pageWidth - 165, 408,
                FontFactory.getFont(FontFactory.HELVETICA, 14, body), Element.ALIGN_CENTER);
        addCertificateText(canvas, name, 235, 343, pageWidth - 165, 381,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 23, navy), Element.ALIGN_CENTER);
        addCertificateText(canvas, "(USN: " + usn + ")", 235, 315, pageWidth - 165, 345,
                FontFactory.getFont(FontFactory.HELVETICA, 13, body), Element.ALIGN_CENTER);
        addCertificateText(canvas, "has been granted No Objection from the College for the purpose of",
                235, 282, pageWidth - 165, 311, FontFactory.getFont(FontFactory.HELVETICA, 13, body), Element.ALIGN_CENTER);
        addCertificateText(canvas, "\"" + type + "\"", 235, 254, pageWidth - 165, 284,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, navy), Element.ALIGN_CENTER);
        addCertificateText(canvas, "Purpose: " + application.getPurpose(), 235, 216, pageWidth - 165, 253,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, navy), Element.ALIGN_CENTER);
        addCertificateText(canvas, formatDate(application.getFromDate()) + " to " + formatDate(application.getToDate()),
                235, 190, pageWidth - 165, 216, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, body), Element.ALIGN_CENTER);
        addCertificateText(canvas, "This certificate is issued electronically and is valid for the above-mentioned purpose only.",
                235, 153, pageWidth - 165, 184, FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(64, 72, 88)), Element.ALIGN_CENTER);

        String verifierUrl = verifierUrl(request, application.getCertificateId());
        BitMatrix matrix = new MultiFormatWriter().encode(verifierUrl, BarcodeFormat.QR_CODE, 112, 112,
                Map.of(EncodeHintType.MARGIN, 1));
        BufferedImage qr = new BufferedImage(112, 112, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 112; y++) for (int x = 0; x < 112; x++) qr.setRGB(x, y, matrix.get(x, y) ? 0xff000000 : 0xffffffff);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(qr, "png", png);
        org.openpdf.text.Image qrImage = org.openpdf.text.Image.getInstance(png.toByteArray());
        qrImage.scaleToFit(95, 95);
        qrImage.scaleToFit(104, 104);
        qrImage.setAbsolutePosition(pageWidth - 158, 282);
        canvas.addImage(qrImage);
        addCertificateText(canvas, "Scan to Verify", pageWidth - 184, 258, pageWidth - 36, 280,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, navy), Element.ALIGN_CENTER);
        addCertificateText(canvas, "NOC ID: " + application.getCertificateId(), pageWidth - 184, 237, pageWidth - 36, 258,
                FontFactory.getFont(FontFactory.HELVETICA, 9, body), Element.ALIGN_CENTER);

        addCertificateText(canvas, "Date of Issue: " + formatDate(application.getIssuedAt().toLocalDate())
                        + "\nValid Till: " + formatDate(application.getToDate()),
                88, 43, 360, 101, FontFactory.getFont(FontFactory.HELVETICA, 11, navy), Element.ALIGN_LEFT);
        addCertificateText(canvas, "Approved electronically by", pageWidth - 265, 94, pageWidth - 72, 116,
                FontFactory.getFont(FontFactory.HELVETICA, 9, body), Element.ALIGN_CENTER);
        addCertificateText(canvas, application.getApprovedBy() == null ? "College Approval Desk" : application.getApprovedBy(),
                pageWidth - 265, 75, pageWidth - 72, 96,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, navy), Element.ALIGN_CENTER);
        addCertificateText(canvas, "City Engineering College", pageWidth - 265, 55, pageWidth - 72, 76,
                FontFactory.getFont(FontFactory.HELVETICA, 9, body), Element.ALIGN_CENTER);
        document.close();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + application.getCertificateId() + "-certificate.pdf\"").body(out.toByteArray());
    }

    private void drawCertificateFrame(PdfWriter writer, Document document) {
        PdfContentByte canvas = writer.getDirectContentUnder();
        float width = document.getPageSize().getWidth();
        float height = document.getPageSize().getHeight();
        canvas.saveState();
        canvas.setColorStroke(new Color(25, 50, 95));
        canvas.setLineWidth(3);
        canvas.rectangle(18, 18, width - 36, height - 36);
        canvas.stroke();
        canvas.setColorStroke(new Color(194, 150, 61));
        canvas.setLineWidth(1.5f);
        canvas.rectangle(27, 27, width - 54, height - 54);
        canvas.stroke();
        canvas.setColorFill(new Color(25, 50, 95));
        canvas.moveTo(28, height - 28); canvas.lineTo(155, height - 28); canvas.lineTo(28, height - 120); canvas.closePath(); canvas.fill();
        canvas.moveTo(width - 28, height - 28); canvas.lineTo(width - 155, height - 28); canvas.lineTo(width - 28, height - 120); canvas.closePath(); canvas.fill();
        canvas.moveTo(28, 28); canvas.lineTo(155, 28); canvas.lineTo(28, 120); canvas.closePath(); canvas.fill();
        canvas.moveTo(width - 28, 28); canvas.lineTo(width - 155, 28); canvas.lineTo(width - 28, 120); canvas.closePath(); canvas.fill();
        canvas.setColorStroke(new Color(194, 150, 61));
        canvas.setLineWidth(2);
        canvas.moveTo(38, height - 112); canvas.lineTo(142, height - 30); canvas.stroke();
        canvas.moveTo(width - 38, height - 112); canvas.lineTo(width - 142, height - 30); canvas.stroke();
        canvas.moveTo(38, 112); canvas.lineTo(142, 30); canvas.stroke();
        canvas.moveTo(width - 38, 112); canvas.lineTo(width - 142, 30); canvas.stroke();
        canvas.setColorFill(new Color(241, 244, 249));
        canvas.rectangle(50, 67, 190, 113); canvas.fill();
        canvas.moveTo(42, 180); canvas.lineTo(145, 238); canvas.lineTo(248, 180); canvas.closePath(); canvas.fill();
        canvas.setColorFill(new Color(232, 236, 244));
        canvas.rectangle(65, 78, 160, 92); canvas.fill();
        canvas.setColorStroke(new Color(218, 224, 234));
        canvas.setLineWidth(1);
        canvas.rectangle(82, 95, 29, 34); canvas.stroke();
        canvas.rectangle(126, 95, 29, 34); canvas.stroke();
        canvas.rectangle(170, 95, 29, 34); canvas.stroke();
        canvas.rectangle(130, 78, 30, 55); canvas.stroke();
        canvas.setColorFill(new Color(25, 50, 95));
        float capY = height - 61;
        canvas.moveTo(91, capY); canvas.lineTo(113, capY + 11); canvas.lineTo(135, capY); canvas.lineTo(113, capY - 11); canvas.closePath(); canvas.fill();
        canvas.rectangle(101, capY - 1, 24, 5); canvas.fill();
        canvas.setColorStroke(new Color(194, 150, 61));
        canvas.setLineWidth(1.3f);
        canvas.moveTo(134, capY); canvas.lineTo(138, capY - 12); canvas.stroke();
        ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                new Phrase("Digital NOC", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(20, 46, 92))),
                151, capY - 5, 0);
        canvas.restoreState();
    }

    private void addCertificateText(PdfContentByte canvas, String text, float left, float bottom,
            float right, float top, Font font, int alignment) {
        ColumnText column = new ColumnText(canvas);
        column.setAlignment(alignment);
        column.setLeading(font.getSize() + 4);
        column.addText(new Phrase(text, font));
        column.setSimpleColumn(left, bottom, right, top);
        try {
            column.go();
        } catch (Exception e) {
            throw new IllegalStateException("Could not lay out certificate text", e);
        }
    }

    private String formatDate(LocalDate date) { return date.format(DateTimeFormatter.ofPattern("dd MMMM yyyy")); }

    private String verifierUrl(HttpServletRequest request, String certificateId) {
        int port = request.getServerPort();
        String portPart = ("http".equals(request.getScheme()) && port == 80) || ("https".equals(request.getScheme()) && port == 443)
                ? "" : ":" + port;
        return request.getScheme() + "://" + request.getServerName() + portPart + request.getContextPath()
                + "/verify-noc.html?nocId=" + java.net.URLEncoder.encode(certificateId, java.nio.charset.StandardCharsets.UTF_8);
    }

    private StudentAccount student(Authentication auth) {
        return students.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
    private NocApplication owned(Long id, Authentication auth) {
        StudentAccount s = student(auth);
        return applications.findByIdAndStudent_Id(id, s.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private Map<String, Object> view(NocApplication a) {
        return Map.ofEntries(
                Map.entry("id", a.getId()), Map.entry("applicationNumber", a.getApplicationNumber()),
                Map.entry("purpose", a.getPurpose()), Map.entry("fromDate", a.getFromDate().toString()),
                Map.entry("toDate", a.getToDate().toString()),
                Map.entry("appliedAt", a.getAppliedAt().toLocalDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))),
                Map.entry("status", a.getStatus().name()), Map.entry("usn", a.getUsn() == null ? "" : a.getUsn()),
                Map.entry("department", a.getDepartment() == null ? "" : a.getDepartment()),
                Map.entry("semester", a.getSemester() == null ? "" : a.getSemester()),
                Map.entry("section", a.getSection() == null ? "" : a.getSection()),
                Map.entry("type", a.getNocType() == null ? "" : a.getNocType().getLabel()),
                Map.entry("supportingDocumentName", a.getSupportingDocumentName() == null ? "" : a.getSupportingDocumentName()));
    }
}
