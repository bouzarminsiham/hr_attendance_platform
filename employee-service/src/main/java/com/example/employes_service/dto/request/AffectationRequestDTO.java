package com.example.employes_service.dto.request;

import lombok.Getter;
import lombok.Setter;

/** Affectation partielle : seuls les champs renseignés sont modifiés. */
@Getter
@Setter
public class AffectationRequestDTO {

    private Long departementId;
    private Long posteId;
    private Long profilId;
    private Long managerId;

    // true = retirer le manager actuel (incompatible avec managerId)
    private Boolean retirerManager;
}
