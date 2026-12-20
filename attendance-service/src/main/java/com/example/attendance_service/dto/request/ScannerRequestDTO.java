package com.example.attendance_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScannerRequestDTO {
    @NotBlank(message = "Le jeton est obligatoire")
    private String jeton;
}