package com.gestion.turnos.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro interceptador que se ejecuta una vez por cada petición HTTP.
 * Extrae el token Bearer del header Authorization, valida su firma y carga
 * el TenantPrincipal (con comercioId) en el contexto de seguridad de Spring.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private final JwtService jwtService;

  public JwtAuthenticationFilter(JwtService jwtService) {
    this.jwtService = jwtService;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

    // Si no hay header Authorization o no empieza con "Bearer ", dejamos pasar la
    // petición
    // como anónima (Spring Security decidirá luego si la ruta es pública o requiere
    // auth).
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      filterChain.doFilter(request, response);
      return;
    }

    String jwt = authHeader.substring(7);
    try {
      Claims claims = jwtService.extractAllClaims(jwt);
      String email = claims.getSubject();
      Long comercioId = claims.get("comercioId", Long.class);

      // Solo autenticamos si el token tiene ambos datos y aún no hay sesión en este
      // hilo
      if (email != null && comercioId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
        // Reconstruimos el principal sin consultar la BD en cada request (stateless)
        TenantPrincipal principal = new TenantPrincipal(comercioId, email, null);
        var authToken = new UsernamePasswordAuthenticationToken(
            principal,
            null,
            principal.getAuthorities());
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
      }
    } catch (JwtException | IllegalArgumentException ex) {
      // Ante token expirado o manipulado, limpiamos el contexto; el EntryPoint
      // devolverá 401
      SecurityContextHolder.clearContext();
    }

    filterChain.doFilter(request, response);
  }
}