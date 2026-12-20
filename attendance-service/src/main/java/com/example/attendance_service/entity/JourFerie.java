package com.example.attendance_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "jours_feries")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class JourFerie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idJourFerie;

    @Column(nullable = false, unique = true)
    private LocalDate date;

    @Column(nullable = false)
    private String libelle; // ex. "Fête du Travail"
}
