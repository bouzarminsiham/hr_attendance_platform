package ma.hrplatform.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * secret : clé HS256 encodée en Base64 (identique à celle de auth-service).
 * publicPaths : chemins accessibles sans token (ex. /api/auth/login).
 */
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(String secret, List<String> publicPaths) {
}
