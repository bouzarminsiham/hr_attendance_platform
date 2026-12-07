package ma.hrplatform.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ma.hrplatform.gateway.config.JwtProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Valide le JWT émis par auth-service, puis transmet l'identité aux services en aval :
 * X-User-Id (claim userId), X-User-Role (claim role), X-Employe-Id (claim employeId, s'il existe).
 * Les services en aval font confiance à ces en-têtes : ils ne doivent pas être joignables depuis l'extérieur.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    static final String HEADER_USER_ID = "X-User-Id";
    static final String HEADER_USER_ROLE = "X-User-Role";
    static final String HEADER_EMPLOYE_ID = "X-Employe-Id";

    private final AntPathMatcher matcher = new AntPathMatcher();
    private final JwtProperties props;
    private final SecretKey key;

    public JwtAuthenticationFilter(JwtProperties props) {
        this.props = props;
        // même convention que auth-service : secret en texte brut (UTF-8), 32 caractères minimum
        this.key = Keys.hmacShaKeyFor(props.secret().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 1. Anti-usurpation : on supprime toute identité fournie par le client
        ServerWebExchange clean = exchange.mutate()
                .request(r -> r.headers(h -> {
                    h.remove(HEADER_USER_ID);
                    h.remove(HEADER_USER_ROLE);
                    h.remove(HEADER_EMPLOYE_ID);
                }))
                .build();

        String path = clean.getRequest().getPath().value();

        // 2. Préflight CORS et chemins publics
        if (clean.getRequest().getMethod() == HttpMethod.OPTIONS || isPublic(path)) {
            return chain.filter(clean);
        }

        // 3. Token obligatoire
        String auth = clean.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return unauthorized(clean);
        }

        try {
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(auth.substring(7)).getPayload();

            // un refresh token ne donne pas accès à l'API
            if ("refresh".equals(claims.get("type"))) {
                return unauthorized(clean);
            }

            Object userId = claims.get("userId");
            Object role = claims.get("role");
            Object employeId = claims.get("employeId");
            if (userId == null || role == null) {
                return unauthorized(clean);
            }

            ServerWebExchange authenticated = clean.mutate()
                    .request(r -> r.headers(h -> {
                        h.set(HEADER_USER_ID, String.valueOf(userId));
                        h.set(HEADER_USER_ROLE, String.valueOf(role));
                        if (employeId != null) {
                            h.set(HEADER_EMPLOYE_ID, String.valueOf(employeId));
                        }
                    }))
                    .build();
            return chain.filter(authenticated);
        } catch (JwtException | IllegalArgumentException e) {
            return unauthorized(clean);
        }
    }

    private boolean isPublic(String path) {
        return props.publicPaths() != null
                && props.publicPaths().stream().anyMatch(p -> matcher.match(p, path));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1; // avant le routage
    }
}
