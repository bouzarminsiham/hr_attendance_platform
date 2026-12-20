package com.example.leave_service.entity;

public enum TypeAbsence {
    CONGE(true),
    MISSION(true),
    FORMATION(true),
    ABSENCE_COURTE(false);

    // une absence valorisée compte comme du temps travaillé dans le pointage
    private final boolean valorisee;

    TypeAbsence(boolean valorisee) {
        this.valorisee = valorisee;
    }

    public boolean isValorisee() {
        return valorisee;
    }
}
