package com.example.backend.certificate;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@RestController
public class QrController {

    private final CertificateRepository certificates;

    public QrController(CertificateRepository certificates) {
        this.certificates = certificates;
    }

    @GetMapping("/api/verify/{certificateNo}/qr")
    public ResponseEntity<byte[]> qr(@PathVariable String certificateNo)
            throws WriterException, IOException {
        if (certificates.findByCertificateNo(certificateNo).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        String url = "http://localhost:5173/?id=" + certificateNo;
        BitMatrix matrix = new QRCodeWriter()
                .encode(url, BarcodeFormat.QR_CODE, 300, 300);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrix, "PNG", out);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(out.toByteArray());
    }
}