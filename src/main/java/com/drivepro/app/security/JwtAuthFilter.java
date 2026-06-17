package com.drivepro.app.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

/**
 * Filtro JWT propio — ejecuta una vez por request.
 *
 * Busca el token en:
 *   1. Cookie "dp_token"  (flujo Thymeleaf — login via POST /login)
 *   2. Header "Authorization: Bearer <token>"  (AJAX / API futura)
 *
 * Si el token es válido, carga el usuario desde BD y autentica el request.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final String COOKIE_NAME = "dp_token";

    private final JwtService jwtService;
    private final DriveProUserDetailsService userDetailsService;

    public JwtAuthFilter(JwtService jwtService,
                         DriveProUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        String token = extractToken(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            if (jwtService.isTokenValid(token)) {
                String correo = jwtService.extractCorreo(token);
                try {
                    UserDetails userDetails = userDetailsService.loadUserByUsername(correo);

                    if (userDetails.isEnabled()) {
                        var auth = new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                        log.debug("Autenticado via JWT: {} {}", correo, userDetails.getAuthorities());
                    }
                } catch (Exception e) {
                    log.warn("No se pudo cargar usuario '{}': {}", correo, e.getMessage());
                }
            }
        }

        chain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        // 1. Cookie (Thymeleaf)
        if (request.getCookies() != null) {
            return Arrays.stream(request.getCookies())
                    .filter(c -> COOKIE_NAME.equals(c.getName()))
                    .map(Cookie::getValue)
                    .findFirst()
                    .orElse(extractFromHeader(request));
        }
        // 2. Authorization header
        return extractFromHeader(request);
    }

    private String extractFromHeader(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
