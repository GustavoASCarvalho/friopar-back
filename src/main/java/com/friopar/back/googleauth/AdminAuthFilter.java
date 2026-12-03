package com.friopar.back.googleauth;

import com.friopar.back.admin.audit.AdminContext;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.springframework.web.filter.OncePerRequestFilter;

public class AdminAuthFilter extends OncePerRequestFilter {

    private final AppAuthProperties authProperties;

    public AdminAuthFilter(AppAuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        String token = authHeader != null && authHeader.startsWith("Bearer ") ? authHeader.substring(7) : null;

        if (token == null) {
            reject(response, "Token ausente.");
            return;
        }

        String email;
        try {
            SecretKey key = Keys.hmacShaKeyFor(authProperties.jwtSecret().getBytes(StandardCharsets.UTF_8));
            var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            Boolean admin = claims.get("admin", Boolean.class);
            if (admin == null || !admin) {
                reject(response, "Acesso restrito a administradores.");
                return;
            }
            email = claims.get("email", String.class);
        } catch (JwtException | IllegalArgumentException e) {
            reject(response, "Token inválido ou expirado.");
            return;
        }

        try {
            AdminContext.set(email);
            chain.doFilter(request, response);
        } finally {
            AdminContext.clear();
        }
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"FORBIDDEN\",\"message\":\"" + message + "\"}");
    }
}
