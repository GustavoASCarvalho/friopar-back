package com.friopar.back.googleauth;

import com.friopar.back.order.CurrentCustomer;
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

public class CustomerAuthFilter extends OncePerRequestFilter {

    private final AppAuthProperties authProperties;

    public CustomerAuthFilter(AppAuthProperties authProperties) {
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
            reject(response, "Faça login pra continuar.");
            return;
        }

        String email;
        try {
            SecretKey key = Keys.hmacShaKeyFor(authProperties.jwtSecret().getBytes(StandardCharsets.UTF_8));
            var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            email = claims.get("email", String.class);
            if (email == null) {
                reject(response, "Token inválido.");
                return;
            }
        } catch (JwtException | IllegalArgumentException e) {
            reject(response, "Token inválido ou expirado.");
            return;
        }

        try {
            CurrentCustomer.set(email);
            chain.doFilter(request, response);
        } finally {
            CurrentCustomer.clear();
        }
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"UNAUTHORIZED\",\"message\":\"" + message + "\"}");
    }
}
