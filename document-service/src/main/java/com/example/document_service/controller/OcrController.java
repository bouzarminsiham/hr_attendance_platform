package com.example.document_service.controller;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.document_service.dto.CinDTO;
import com.example.document_service.service.OcrService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/ocr")
@RequiredArgsConstructor
public class OcrController {

    private final OcrService service;

    @PostMapping(value = "/cin", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CinDTO lire(@RequestParam("fichier") MultipartFile fichier)
            throws IOException, InterruptedException {
        return service.lireCin(fichier);
    }
}