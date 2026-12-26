package com.example.backend.certificate;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@RestController
public class PdfController {

    private final CertificateRepository certificates;

    public PdfController(CertificateRepository certificates) {
        this.certificates = certificates;
    }

    @GetMapping("/api/verify/{certificateNo}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable String certificateNo)
            throws IOException, WriterException {
        Certificate c = certificates.findByCertificateNo(certificateNo).orElse(null);
        if (c == null || c.isRevoked()) {
            return ResponseEntity.notFound().build();
        }

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            BitMatrix matrix = new QRCodeWriter().encode(
                    "http://localhost:5173/?id=" + certificateNo,
                    BarcodeFormat.QR_CODE, 300, 300);

            try (PDPageContentStream out = new PDPageContentStream(doc, page)) {
                write(out, "CERTIFICATE", 26, 750);
                write(out, "Certificate No: " + c.getCertificateNo(), 14, 680);
                write(out, "Name: " + c.getStudentName(), 14, 650);
                write(out, "Course: " + c.getCourse(), 14, 620);
                write(out, "Grade: " + c.getGrade(), 14, 590);
                write(out, "Issue Date: " + c.getIssueDate(), 14, 560);
                write(out, "Issued By: " + c.getIssuedBy(), 14, 530);
                out.drawImage(LosslessFactory.createFromImage(
                        doc, MatrixToImageWriter.toBufferedImage(matrix)), 220, 320, 150, 150);
                write(out, "Scan to verify", 12, 300);
            }

            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            doc.save(bytes);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header("Content-Disposition",
                            "attachment; filename=certificate.pdf")
                    .body(bytes.toByteArray());
        }
    }

    private void write(PDPageContentStream out, String text, int size, int y)
            throws IOException {
        out.beginText();
        out.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), size);
        out.newLineAtOffset(80, y);
        out.showText(text);
        out.endText();
    }
}