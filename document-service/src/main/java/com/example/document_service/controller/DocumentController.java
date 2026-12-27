package com.example.document_service.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.document_service.dto.DocumentResponseDTO;
import com.example.document_service.entity.*;
import com.example.document_service.service.DocumentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponseDTO deposer(@RequestParam("fichier") MultipartFile fichier,
                                       @RequestParam("typeDocument") TypeDocument type,
                                       @RequestParam(value = "employeId", required = false) Long employeId) throws IOException {
        return service.deposer(fichier, type, employeId);
    }

    @GetMapping
    public List<DocumentResponseDTO> lister(
            @RequestParam(value = "employeId", required = false) Long employeId) {
        return service.lister(employeId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> telecharger(@PathVariable Long id) {
        Document d = service.trouver(id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(d.getNomFichier(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(service.contenu(d));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}