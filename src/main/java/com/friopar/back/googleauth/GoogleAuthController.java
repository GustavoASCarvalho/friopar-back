package com.friopar.back.googleauth;

import com.friopar.back.admin.AdminUserRepository;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class GoogleAuthController {

    private static final long TOKEN_TTL_HOURS = 24;
    // How long past expiration we still accept a token for silent refresh — covers "left the tab
    // open over the weekend" without requiring a brand new Google login every single day.
    private static final long REFRESH_GRACE_DAYS = 7;

    private final GoogleIdTokenVerifier verifier;
    private final AppAuthProperties authProperties;
    private final AdminUserRepository adminUserRepository;

    public GoogleAuthController(GoogleIdTokenVerifier verifier, AppAuthProperties authProperties,
                                 AdminUserRepository adminUserRepository) {
        this.verifier = verifier;
        this.authProperties = authProperties;
        this.adminUserRepository = adminUserRepository;
    }

    @PostMapping("/google")
    public GoogleAuthResponse login(@Valid @RequestBody GoogleLoginRequest request) {
        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(request.credential());
        } catch (GeneralSecurityException | IOException | IllegalArgumentException e) {
            throw new GoogleAuthException("Não foi possível verificar o login do Google.", e);
        }
        if (idToken == null) {
            throw new GoogleAuthException("Token do Google inválido ou expirado.");
        }

        GoogleIdToken.Payload payload = idToken.getPayload();
        String subject = payload.getSubject();
        String name = (String) payload.get("name");
        String email = payload.getEmail();
        String picture = (String) payload.get("picture");

        boolean admin = email != null && adminUserRepository.existsById(email.toLowerCase());
        String appToken = issueToken(subject, name, email, picture, admin);
        return new GoogleAuthResponse(appToken, name, email, picture, admin);
    }

    /**
     * Re-issues an app token from the caller's own (possibly already-expired, within
     * {@link #REFRESH_GRACE_DAYS}) token — no fresh Google credential needed. The admin claim is
     * recomputed from the database rather than copied from the old token, so a user removed from
     * admin_users loses admin access on their very next refresh instead of keeping it until the
     * token's original expiry.
     */
    @PostMapping("/refresh")
    public GoogleAuthResponse refresh(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = authHeader != null && authHeader.startsWith("Bearer ") ? authHeader.substring(7) : null;
        if (token == null) {
            throw new GoogleAuthException("Token ausente.");
        }

        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(signingKey()).build().parseSignedClaims(token).getPayload();
        } catch (ExpiredJwtException e) {
            claims = e.getClaims();
            if (claims.getExpiration().toInstant().isBefore(Instant.now().minus(REFRESH_GRACE_DAYS, ChronoUnit.DAYS))) {
                throw new GoogleAuthException("Sessão expirada. Faça login novamente.");
            }
        } catch (JwtException | IllegalArgumentException e) {
            throw new GoogleAuthException("Token inválido.");
        }

        String subject = claims.getSubject();
        String name = claims.get("name", String.class);
        String email = claims.get("email", String.class);
        String picture = claims.get("picture", String.class);
        boolean admin = email != null && adminUserRepository.existsById(email.toLowerCase());

        String appToken = issueToken(subject, name, email, picture, admin);
        return new GoogleAuthResponse(appToken, name, email, picture, admin);
    }

    private String issueToken(String subject, String name, String email, String picture, boolean admin) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(subject)
            .claim("name", name)
            .claim("email", email)
            .claim("picture", picture)
            .claim("admin", admin)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(TOKEN_TTL_HOURS, ChronoUnit.HOURS)))
            .signWith(signingKey())
            .compact();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(authProperties.jwtSecret().getBytes(StandardCharsets.UTF_8));
    }
}
