package com.example.backend.certificate;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.security.GeneralSecurityException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class CertificateController {

    private final CertificateRepository certificates;
    private final SignatureService signer;
    private final AuditLogRepository logs;

    public CertificateController(CertificateRepository certificates,
                                 SignatureService signer,
                                 AuditLogRepository logs) {
        this.certificates = certificates;
        this.signer = signer;
        this.logs = logs;
    }

    record IssueRequest(@NotBlank @Pattern(regexp = "[^|]+") String studentName,
                        @NotBlank @Email @Pattern(regexp = "[^|]+") String studentEmail,
                        @NotBlank @Pattern(regexp = "[^|]+") String course,
                        @NotBlank @Pattern(regexp = "[^|]+") String grade) {}

    @PostMapping("/certificates")
    public ResponseEntity<?> issue(@Valid @RequestBody IssueRequest req,
                                   Authentication auth) throws GeneralSecurityException {
        boolean isIssuer = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ISSUER"));
        if (!isIssuer) {
            return ResponseEntity.status(403).body("Only issuer can issue certificates");
        }
        Certificate c = new Certificate();
        c.setCertificateNo("CERT-" + UUID.randomUUID().toString().substring(0, 13));
        c.setStudentName(req.studentName());
        c.setStudentEmail(req.studentEmail());
        c.setCourse(req.course());
        c.setGrade(req.grade());
        c.setIssueDate(LocalDate.now());
        c.setIssuedBy(auth.getName());
        c.setSignature(signer.sign(dataOf(c)));
        certificates.save(c);
        return ResponseEntity.status(201).body(c);
    }

    @GetMapping("/verify/{certificateNo}")
    public ResponseEntity<?> verify(@PathVariable String certificateNo,
                                    HttpServletRequest request)
            throws GeneralSecurityException {
        Certificate c = certificates.findByCertificateNo(certificateNo).orElse(null);
        if (c == null) {
            log(certificateNo, "NOT_FOUND", request);
            return ResponseEntity.status(404).body("Certificate not found");
        }
        String status = !signer.verify(dataOf(c), c.getSignature()) ? "TAMPERED"
                : c.isRevoked() ? "REVOKED" : "VALID";
        log(certificateNo, status, request);
        return ResponseEntity.ok(Map.of("status", status, "certificate", c));
    }

    private void log(String certificateNo, String result, HttpServletRequest request) {
        AuditLog entry = new AuditLog();
        entry.setCertificateNo(certificateNo.substring(0, Math.min(certificateNo.length(), 50)));
        entry.setResult(result);
        entry.setIpAddress(request.getRemoteAddr());
        entry.setCheckedAt(LocalDateTime.now());
        logs.save(entry);
    }

    private String dataOf(Certificate c) {
        return String.join("|", c.getCertificateNo(), c.getStudentName(),
                c.getStudentEmail(), c.getCourse(), c.getGrade(),
                c.getIssueDate().toString(), c.getIssuedBy());
    }
}