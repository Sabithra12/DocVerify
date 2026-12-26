package com.example.backend.certificate;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.util.Base64;

@Service
public class SignatureService {

    private final PrivateKey privateKey;
    private final PublicKey publicKey;

    public SignatureService() throws Exception {
        Path dir = Path.of("keys");
        Path priv = dir.resolve("private.key");
        Path pub = dir.resolve("public.key");

        if (Files.notExists(priv)) {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            Files.createDirectories(dir);
            Files.write(priv, pair.getPrivate().getEncoded());
            Files.write(pub, pair.getPublic().getEncoded());
        }

        KeyFactory factory = KeyFactory.getInstance("RSA");
        privateKey = factory.generatePrivate(
                new PKCS8EncodedKeySpec(Files.readAllBytes(priv)));
        publicKey = factory.generatePublic(
                new X509EncodedKeySpec(Files.readAllBytes(pub)));
    }

    public String sign(String data) throws GeneralSecurityException {
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(privateKey);
        s.update(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(s.sign());
    }

    public boolean verify(String data, String signature) throws GeneralSecurityException {
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initVerify(publicKey);
        s.update(data.getBytes(StandardCharsets.UTF_8));
        return s.verify(Base64.getDecoder().decode(signature));
    }
}