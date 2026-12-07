package com.example.auth_service.repository;

import com.example.auth_service.entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, Long> {

    boolean existsByJti(String jti);

    @Transactional
    @Modifying
    @Query("DELETE FROM RevokedToken r WHERE r.expiryDate < :now")
    void deleteAllExpiredBefore(@Param("now") LocalDateTime now);
}
