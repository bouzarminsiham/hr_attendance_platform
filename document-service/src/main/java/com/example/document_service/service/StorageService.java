package com.example.document_service.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.document_service.exception.NotFoundException;

@Service
public class StorageService {

    @Value("${documents.storage-dir}")
    private String dossier;

    public String enregistrer(MultipartFile fichier) throws IOException {
        String nom = UUID.randomUUID().toString();
        Path racine = Path.of(dossier);
        Files.createDirectories(racine);
        try (InputStream contenu = fichier.getInputStream()) {
            Files.copy(contenu, racine.resolve(nom));
        }
        return nom;
    }

    public Resource lire(String nom) {
        Path chemin = Path.of(dossier).resolve(nom);
        if (!Files.exists(chemin)) {
            throw new NotFoundException("Fichier introuvable");
        }
        return new FileSystemResource(chemin);
    }

    public void effacer(String nom) throws IOException {
        Files.deleteIfExists(Path.of(dossier).resolve(nom));
    }
}