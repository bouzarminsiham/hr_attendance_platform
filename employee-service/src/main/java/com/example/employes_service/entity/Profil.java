package com.example.employes_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.Set;

/** Profil horaire : un ensemble de créneaux + les jours travaillés. Affecté aux employés. */
@Entity
@Table(name = "profils")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Profil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idProfil;

    @Column(nullable = false)
    private String nom;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "profil_jours", joinColumns = @JoinColumn(name = "profil_id"))
    @Column(name = "jour", nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Set<DayOfWeek> joursTravailles = new HashSet<>();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "profil_creneaux",
            joinColumns = @JoinColumn(name = "profil_id"),
            inverseJoinColumns = @JoinColumn(name = "creneau_id"))
    @Builder.Default
    private Set<Creneau> creneaux = new HashSet<>();
}
