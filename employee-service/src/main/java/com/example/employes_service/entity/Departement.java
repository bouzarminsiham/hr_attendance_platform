package com.example.employes_service.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "departements")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Departement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idDepartement;

    @Column(nullable = false)
    private String departementName;

    @Column(nullable = false)
    @Builder.Default
    private boolean actif = true;
}
