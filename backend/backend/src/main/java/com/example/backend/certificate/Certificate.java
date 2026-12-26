package com.example.backend.certificate;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Entity
@Table(name = "certificates")
@Getter
@Setter
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String certificateNo;

    private String studentName;
    private String studentEmail;
    private String course;
    private String grade;
    private LocalDate issueDate;
    private String issuedBy;

    @Column(length = 512)
    private String signature;

    private boolean revoked;
}