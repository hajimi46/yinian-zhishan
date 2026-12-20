package cn.yinian.admin.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/** JWT issue / parse helper. access token 8h, refresh token 7d. */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long accessTtlMs;
    private final long refreshTtlMs;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-ttl-hours}") long accessHours,
            @Value("${app.jwt.refresh-token-ttl-days}") long refreshDays) {
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(secret);
        } catch (Exception e) {
            bytes = secret.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.accessTtlMs = accessHours * 3600_000L;
        this.refreshTtlMs = refreshDays * 24 * 3600_000L;
    }

    public String issueAccess(Long adminId, String username) {
        return issue(adminId, username, accessTtlMs, "access");
    }

    public String issueRefresh(Long adminId, String username) {
        return issue(adminId, username, refreshTtlMs, "refresh");
    }

    /** Mini-program token: uid = volunteerId, type = mp (isolated from admin tokens). */
    public String issueMp(Long volunteerId, String openid) {
        return issue(volunteerId, openid, accessTtlMs, "mp");
    }

    public boolean isMp(Claims claims) {
        return "mp".equals(claims.get("type"));
    }

    private String issue(Long adminId, String username, long ttl, String type) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", adminId);
        claims.put("username", username);
        claims.put("type", type);
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttl))
                .signWith(key)
                .compact();
    }

    /** Parse and validate. Throws JwtException if invalid/expired. */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public Long getAdminId(Claims claims) {
        Object v = claims.get("uid");
        return v instanceof Number ? ((Number) v).longValue() : Long.valueOf(String.valueOf(v));
    }

    public String getUsername(Claims claims) {
        return String.valueOf(claims.get("username"));
    }
}
