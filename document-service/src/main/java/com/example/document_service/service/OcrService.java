package com.example.document_service.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.document_service.dto.CinDTO;
import com.example.document_service.exception.*;
import com.example.document_service.security.CurrentUser;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OcrService {

    private static final Pattern NUMERO = Pattern.compile("\\b[A-Z]{1,2}\\d{5,6}\\b");
    private static final Pattern DATE = Pattern.compile("\\b(\\d{2})[./-](\\d{2})[./-](\\d{4})\\b");
    private static final Pattern MOTS = Pattern.compile("\\p{Lu}{2,}([ '-]\\p{Lu}{2,})*");
    private static final List<String> TITRES = List.of("ROYAUME", "MAROC", "CARTE", "NATIONALE", "IDENTIT");

    private final CurrentUser currentUser;

    public CinDTO lireCin(MultipartFile fichier) throws IOException, InterruptedException {
        if (!currentUser.hasAnyRole("RH")) {
            throw new ForbiddenException("Réservé au RH");
        }
        String type = fichier.getContentType();
        if (fichier.isEmpty() || !("image/jpeg".equals(type) || "image/png".equals(type))) {
            throw new BadRequestException("Image JPEG ou PNG obligatoire");
        }
        return analyser(lireTexte(fichier));
    }

    // (1) Tesseract : image -> texte
    private String lireTexte(MultipartFile fichier) throws IOException, InterruptedException {
        Path image = Files.createTempFile("cin-", ".img");
        Path sortie = Files.createTempFile("ocr-", ".txt");
        try {
            try (InputStream in = fichier.getInputStream()) {
                Files.copy(in, image, StandardCopyOption.REPLACE_EXISTING);
            }
            Process p = new ProcessBuilder("tesseract", image.toString(), "stdout", "-l", "fra")
                    .redirectOutput(sortie.toFile())
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (!p.waitFor(30, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                throw new BadRequestException("Lecture trop longue");
            }
            if (p.exitValue() != 0) {
                throw new BadRequestException("Image illisible");
            }
            return Files.readString(sortie, StandardCharsets.UTF_8);
        } finally {
            Files.deleteIfExists(image);   // on ne garde pas la carte
            Files.deleteIfExists(sortie);
        }
    }

    // (2) tri : texte -> champs
    static CinDTO analyser(String texte) {
        Matcher n = NUMERO.matcher(texte);
        String numero = n.find() ? n.group() : null;

        List<String> noms = texte.lines().map(String::trim)
                .filter(l -> MOTS.matcher(l).matches())
                .filter(l -> TITRES.stream().noneMatch(l::contains))
                .toList();
        String prenom = noms.size() > 0 ? noms.get(0) : null;
        String nom = noms.size() > 1 ? noms.get(1) : null;

        LocalDate naissance = null;   // la date la plus ancienne de la carte
        Matcher d = DATE.matcher(texte);
        while (d.find()) {
            try {
                LocalDate date = LocalDate.of(Integer.parseInt(d.group(3)),
                        Integer.parseInt(d.group(2)), Integer.parseInt(d.group(1)));
                if (naissance == null || date.isBefore(naissance)) {
                    naissance = date;
                }
            } catch (DateTimeException e) {
                // date mal lue : ignorée
            }
        }
        return new CinDTO(nom, prenom, numero, naissance);
    }
}