package com.example.attendance_service.entity;

/** Nature d'un jour pour un employé ; le facteur s'applique aux heures supplémentaires validées. */
public enum TypeJour {
    TRAVAILLE(1.25), // +25 %
    REPOS(1.50),     // +50 %
    FERIE(2.00);     // +100 %

    private final double facteur;

    TypeJour(double facteur) {
        this.facteur = facteur;
    }

    public double facteur() {
        return facteur;
    }
}
