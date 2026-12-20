package com.example.attendance_service.repository;

import com.example.attendance_service.entity.SessionQr;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface SessionQrRepository extends JpaRepository<SessionQr, String> {

    /** Supprime les jetons expirés avant la date donnée (l'endpoint de génération étant public, la table ne doit pas gonfler). */
    @Transactional
    @Modifying
    @Query("delete from SessionQr s where s.dateExpiration < :limite")
    int purgerExpires(@Param("limite") LocalDateTime limite);
}
