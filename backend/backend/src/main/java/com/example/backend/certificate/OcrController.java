package com.example.backend.certificate;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.*;
import java.util.regex.Pattern;

@RestController
public class OcrController {

    private final CertificateRepository certificates;
    private final SignatureService signer;
    private final RestClient ai = RestClient.builder()
            .requestFactory(new SimpleClientHttpRequestFactory())
            .baseUrl("http://127.0.0.1:8000")
            .build();

    public OcrController(CertificateRepository certificates, SignatureService signer) {
        this.certificates = certificates;
        this.signer = signer;
    }

    record AiResult(boolean checked, List<String> tampered) {}

    @PostMapping("/api/verify/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file)
            throws IOException, TesseractException, GeneralSecurityException {
        BufferedImage image = toImage(file);
        if (image == null) {
            return ResponseEntity.badRequest().body("Upload a PDF or image");
        }

        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath("tessdata");
        tesseract.setLanguage("eng");
        String text = tesseract.doOCR(image);

        var match = Pattern.compile("CERT-([0-9a-fOlI]{8})-([0-9a-fOlI]{4})").matcher(text);
        if (!match.find()) {
            return ResponseEntity.ok(Map.of("status", "NUMBER_NOT_FOUND"));
        }
        String number = "CERT-" + fix(match.group(1)) + "-" + fix(match.group(2));
        Certificate c = certificates.findByCertificateNo(number).orElse(null);
        if (c == null) {
            return ResponseEntity.ok(Map.of("status", "FAKE", "certificateNo", number));
        }

        String data = String.join("|", c.getCertificateNo(), c.getStudentName(),
                c.getStudentEmail(), c.getCourse(), c.getGrade(),
                c.getIssueDate().toString(), c.getIssuedBy());
        if (!signer.verify(data, c.getSignature())) {
            return ResponseEntity.ok(Map.of("status", "TAMPERED", "certificateNo", number));
        }

        Set<String> lines = new HashSet<>();
        text.lines().forEach(line -> lines.add(clean(
                line.strip().replaceAll("(\\s+[^\\p{L}\\p{N}\\s]+)+$", ""))));

        List<String> mismatched = new ArrayList<>();
        if (!lines.contains(clean("Name: " + c.getStudentName()))) mismatched.add("Name");
        if (!lines.contains(clean("Course: " + c.getCourse()))) mismatched.add("Course");
        if (!lines.contains(clean("Grade: " + c.getGrade()))) mismatched.add("Grade");
        if (!lines.contains(clean("Issue Date: " + c.getIssueDate()))) mismatched.add("Issue Date");

        AiResult result = askAi(image);

        String status = c.isRevoked() ? "REVOKED"
                : mismatched.isEmpty() && result.tampered().isEmpty()
                ? "MATCHED" : "SUSPICIOUS";
        return ResponseEntity.ok(Map.of("status", status,
                "certificateNo", number, "mismatched", mismatched,
                "aiChecked", result.checked(), "aiTampered", result.tampered()));
    }

    private AiResult askAi(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        var body = new LinkedMultiValueMap<String, Object>();
        body.add("file", new ByteArrayResource(out.toByteArray()) {
            @Override
            public String getFilename() {
                return "page.png";
            }
        });
        try {
            AiResult result = ai.post().uri("/check")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(AiResult.class);
            return result != null ? result : new AiResult(false, List.of());
        } catch (RestClientException e) {
            return new AiResult(false, List.of());
        }
    }

    private BufferedImage toImage(MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        if (bytes.length > 4 && new String(bytes, 0, 4).equals("%PDF")) {
            try (PDDocument doc = Loader.loadPDF(bytes)) {
                return new PDFRenderer(doc).renderImageWithDPI(0, 200);
            }
        }
        BufferedImage small = ImageIO.read(new ByteArrayInputStream(bytes));
        if (small == null || small.getWidth() >= 1600) {
            return small;
        }
        int height = small.getHeight() * 1600 / small.getWidth();
        BufferedImage big = new BufferedImage(1600, height, BufferedImage.TYPE_INT_RGB);
        var g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(small, 0, 0, 1600, height, null);
        g.dispose();
        return big;
    }

    private String fix(String s) {
        return s.replace('O', '0').replace('l', '1').replace('I', '1');
    }

    private String clean(String s) {
        return s.replaceAll("\\s", "").toLowerCase();
    }
}