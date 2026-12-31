package com.example.document_service.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.example.document_service.client.EmployeeClient;
import com.example.document_service.entity.*;
import com.example.document_service.exception.*;
import com.example.document_service.repository.DocumentRepository;
import com.example.document_service.security.CurrentUser;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock DocumentRepository repository;     // les doublures
    @Mock StorageService storage;
    @Mock EmployeeClient employeeClient;
    @Mock CurrentUser currentUser;
    @InjectMocks DocumentService service;    // la classe testée

    @Test
    void unEmployeNeListePasLesDocumentsDUnAutre() {
        when(currentUser.employeId()).thenReturn(2L);
        when(currentUser.hasAnyRole("RH")).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.lister(1L));
        verifyNoInteractions(repository);
    }

    @Test
    void unEmployeListeSesDocuments() {
        when(currentUser.employeId()).thenReturn(2L);
        when(repository.findByEmployeIdAndSupprimeLogiquementFalse(2L)).thenReturn(List.of());

        assertTrue(service.lister(null).isEmpty());
    }

    @Test
    void unFichierTexteEstRefuse() {
        when(currentUser.employeId()).thenReturn(2L);
        var fichier = new MockMultipartFile("fichier", "a.txt", "text/plain", "x".getBytes());

        assertThrows(BadRequestException.class,
                () -> service.deposer(fichier, TypeDocument.CIN, null));
        verifyNoInteractions(storage, repository);
    }

    @Test
    void supprimerMarqueLeDocumentSansLEffacer() {
        Document d = new Document();
        d.setEmployeId(2L);
        when(repository.findById(3L)).thenReturn(Optional.of(d));
        when(currentUser.employeId()).thenReturn(2L);
        when(currentUser.hasAnyRole("RH")).thenReturn(false);

        service.supprimer(3L);

        assertTrue(d.isSupprimeLogiquement());
        verify(repository).save(d);
    }
}