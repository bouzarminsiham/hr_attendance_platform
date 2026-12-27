package com.example.document_service.service;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.document_service.client.EmployeeClient;
import com.example.document_service.dto.DocumentResponseDTO;
import com.example.document_service.entity.*;
import com.example.document_service.exception.*;
import com.example.document_service.repository.DocumentRepository;
import com.example.document_service.security.CurrentUser;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final Set<String> TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    private final DocumentRepository repository;
    private final StorageService storage;
    private final EmployeeClient employeeClient;
    private final CurrentUser currentUser;

    public DocumentResponseDTO deposer(MultipartFile fichier, TypeDocument type, Long demande)
            throws IOException {
        Long proprietaire = proprietaire(demande);
        String contentType = fichier.getContentType();
        if (fichier.isEmpty() || contentType == null || !TYPES.contains(contentType)) {
            throw new BadRequestException("Fichier PDF, JPEG ou PNG obligatoire");
        }
        String nom = fichier.getOriginalFilename();
        if (nom == null || nom.isBlank()) {
            nom = "document";
        }
        if (nom.length() > 255) {
            nom = nom.substring(nom.length() - 255);
        }

        Document d = new Document();
        d.setNomFichier(nom);
        d.setTypeDocument(type);
        d.setContentType(contentType);
        d.setTailleOctets(fichier.getSize());
        d.setEmployeId(proprietaire);
        d.setCheminStockage(storage.enregistrer(fichier));
        try {
            return DocumentResponseDTO.de(repository.save(d));
        } catch (RuntimeException e) {
            storage.effacer(d.getCheminStockage());   // pas de fichier orphelin
            throw e;
        }
    }

    public List<DocumentResponseDTO> lister(Long demande) {
        return repository.findByEmployeIdAndSupprimeLogiquementFalse(proprietaire(demande))
                .stream().map(DocumentResponseDTO::de).toList();
    }

    public Document trouver(Long id) {
        Document d = repository.findById(id)
                .filter(doc -> !doc.isSupprimeLogiquement())
                .orElseThrow(() -> new NotFoundException("Document introuvable"));
        verifierDroit(d.getEmployeId());
        return d;
    }

    public Resource contenu(Document d) {
        return storage.lire(d.getCheminStockage());
    }

    public void supprimer(Long id) {
        Document d = trouver(id);
        d.setSupprimeLogiquement(true);
        repository.save(d);
    }

    // de qui parle-t-on ? de moi par défaut, d'un autre si je suis RH
    private Long proprietaire(Long demande) {
        Long moi = currentUser.employeId();
        if (demande == null) {
            if (moi == null) {
                throw new BadRequestException("employeId obligatoire");
            }
            return moi;
        }
        verifierDroit(demande);
        if (!demande.equals(moi)) {
            employeeClient.verifierExiste(demande);
        }
        return demande;
    }

    private void verifierDroit(Long employeId) {
        if (!currentUser.hasAnyRole("RH") && !employeId.equals(currentUser.employeId())) {
            throw new ForbiddenException("Accès interdit à ce document");
        }
    }
}