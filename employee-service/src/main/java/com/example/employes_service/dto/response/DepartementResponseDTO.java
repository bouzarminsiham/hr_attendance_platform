package com.example.employes_service.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DepartementResponseDTO {
    private Long idDepartement;
    private String departementName;
    private boolean actif;
    private long nombreEmployesActifs;
}
