package com.example.document_service.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.document_service.entity.Document;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByEmployeIdAndSupprimeLogiquementFalse(Long employeId);
}