package com.example.backend.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    record RegisterRequest(@NotBlank String name,
                           @NotBlank @Email String email,
                           @NotBlank @Size(min = 8) String password) {}

    record LoginRequest(String email, String password) {}

    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody RegisterRequest req,
                                           BindingResult result) {
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body("Invalid details");
        }
        if (users.findByEmail(req.email()).isPresent()) {
            return ResponseEntity.status(409).body("Email already registered");
        }
        User user = new User();
        user.setName(req.name());
        user.setEmail(req.email());
        user.setPassword(encoder.encode(req.password()));
        user.setRole(Role.STUDENT);
        users.save(user);
        return ResponseEntity.status(201).body("Registered successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody LoginRequest req) {
        User user = users.findByEmail(req.email()).orElse(null);
        if (user == null || req.password() == null
                || !encoder.matches(req.password(), user.getPassword())) {
            return ResponseEntity.status(401).body("Wrong email or password");
        }
        return ResponseEntity.ok(jwt.createToken(user));
    }
}