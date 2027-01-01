package com.example.document_service.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "documents")
@Getter @Setter @NoArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_document")
    private Long idDocument;

    @Column(name = "nom_fichier", nullable = false)
    private String nomFichier;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_document", nullable = false)
    private TypeDocument typeDocument;

    @Column(name = "chemin_stockage", nullable = false, unique = true)
    private String cheminStockage;          // où est le fichier

    @Column(name = "content_type", nullable = false)
    private String contentType;             // PDF, image...

    @Column(name = "taille_octets", nullable = false)
    private Long tailleOctets;

    @Column(name = "employe_id", nullable = false)
    private Long employeId;                 // propriétaire

    @Column(name = "date_depot", nullable = false)
    private LocalDateTime dateDepot = LocalDateTime.now();   // rempli à la création

    @Column(name = "supprime_logiquement", nullable = false)
    private boolean supprimeLogiquement = false;             // pas encore supprimé
}