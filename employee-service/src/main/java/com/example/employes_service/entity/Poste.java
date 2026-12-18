package com.example.employes_service.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "postes")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Poste {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idPoste;

    @Column(nullable = false)
    private String intitule;

    @Column
    private String description;
}
