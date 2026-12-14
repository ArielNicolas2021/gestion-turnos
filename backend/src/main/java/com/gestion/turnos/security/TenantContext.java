package com.gestion.turnos.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class TenantContext {

  public Long getCurrentComercioId() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null && auth.getPrincipal() instanceof TenantPrincipal principal) {
      return principal.comercioId();
    }
    throw new AccessDeniedException("No se pudo identificar el comercio autenticado.");
  }
}