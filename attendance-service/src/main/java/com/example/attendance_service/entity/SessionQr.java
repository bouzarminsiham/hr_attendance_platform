package com.example.attendance_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "sessions_qr")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SessionQr {

    @Id
    private String jeton;

    @Column(nullable = false)
    private LocalDateTime dateExpiration;

    @Column(nullable = false)
    @Builder.Default
    private boolean utilise = false;
}
