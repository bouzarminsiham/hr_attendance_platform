package com.example.attendance_service.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/** Utilisateur courant : rôle, userId et employeId lus dans le JWT. */
@Component
public class CurrentUser {

    public boolean hasAnyRole(String... roles) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> Arrays.stream(roles).anyMatch(r -> a.equals("ROLE_" + r)));
    }

    /** Id de la fiche employé liée au compte, ou null (ex. administrateur sans fiche). */
    public Long employeId() {
        return claimAsLong("employeId");
    }

    public Long userId() {
        return claimAsLong("userId");
    }

    private Long claimAsLong(String name) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            Object valeur = jwtAuth.getToken().getClaim(name);
            if (valeur instanceof Number n) {
                return n.longValue();
            }
            if (valeur instanceof String s) {
                try {
                    return Long.parseLong(s);
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }
}
