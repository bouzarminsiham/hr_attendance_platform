package com.example.employes_service.controller;

import com.example.employes_service.dto.request.PosteRequestDTO;
import com.example.employes_service.dto.response.PosteResponseDTO;
import com.example.employes_service.service.PosteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/postes")
@RequiredArgsConstructor
public class PosteController {

    private final PosteService posteService;

    @GetMapping
    public ResponseEntity<List<PosteResponseDTO>> getPostes() {
        return ResponseEntity.ok(posteService.getAll());
    }

    @PostMapping
    public ResponseEntity<PosteResponseDTO> create(@Valid @RequestBody PosteRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(posteService.create(dto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<PosteResponseDTO> update(@PathVariable Long id, @Valid @RequestBody PosteRequestDTO dto) {
        return ResponseEntity.ok(posteService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        posteService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
