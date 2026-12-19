package com.example.healthapi.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Authenticates requests carrying a bearer token issued by {@link TokenService}. */
public class TokenAuthFilter extends OncePerRequestFilter {

    private final TokenService tokenService;

    public TokenAuthFilter(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String auth = request.getHeader("Authorization");
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = auth.substring(7).trim();
            if (tokenService.isValid(token)) {
                AbstractAuthenticationToken at = new AbstractAuthenticationToken(List.of(
                        new SimpleGrantedAuthority("SCOPE_patient.read"),
                        new SimpleGrantedAuthority("SCOPE_observation.read"))) {
                    @Override public Object getCredentials() { return null; }
                    @Override public Object getPrincipal() { return "client-demo"; }
                };
                at.setAuthenticated(true);
                SecurityContextHolder.getContext().setAuthentication(at);
            }
        }
        filterChain.doFilter(request, response);
    }
}
