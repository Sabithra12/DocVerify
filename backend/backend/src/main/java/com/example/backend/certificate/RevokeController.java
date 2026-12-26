package com.example.backend.certificate;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class RevokeController {

    private final CertificateRepository certificates;

    public RevokeController(CertificateRepository certificates) {
        this.certificates = certificates;
    }

    @PostMapping("/api/certificates/{certificateNo}/revoke")
    public ResponseEntity<String> revoke(@PathVariable String certificateNo,
                                         Authentication auth) {
        Certificate c = certificates.findByCertificateNo(certificateNo).orElse(null);
        if (c == null) {
            return ResponseEntity.status(404).body("Certificate not found");
        }
        boolean isIssuer = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ISSUER"));
        if (!isIssuer || !c.getIssuedBy().equals(auth.getName())) {
            return ResponseEntity.status(403).body("Not allowed");
        }
        c.setRevoked(true);
        certificates.save(c);
        return ResponseEntity.ok("Certificate revoked");
    }
}