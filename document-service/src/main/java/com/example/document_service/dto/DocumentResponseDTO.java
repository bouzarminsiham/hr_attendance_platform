package com.example.document_service.dto;

import java.time.LocalDateTime;
import com.example.document_service.entity.*;

public record DocumentResponseDTO(Long idDocument, String nomFichier, TypeDocument typeDocument,
                                  String contentType, Long tailleOctets, Long employeId, LocalDateTime dateDepot) {

    public static DocumentResponseDTO de(Document d) {
        return new DocumentResponseDTO(d.getIdDocument(), d.getNomFichier(), d.getTypeDocument(),
                d.getContentType(), d.getTailleOctets(), d.getEmployeId(), d.getDateDepot());
    }
}