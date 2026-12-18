package com.example.employes_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

/** Plage horaire réutilisable (ex. 08:00-12:00). N'appartient à aucun profil en particulier. */
@Entity
@Table(name = "creneaux")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Creneau {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCreneau;

    @Column(nullable = false)
    private LocalTime heureDebut;

    @Column(nullable = false)
    private LocalTime heureFin;
}
