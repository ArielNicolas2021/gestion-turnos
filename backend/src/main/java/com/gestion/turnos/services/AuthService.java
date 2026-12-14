package com.gestion.turnos.services;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gestion.turnos.dtos.auth.AuthResponse;
import com.gestion.turnos.dtos.auth.LoginRequest;
import com.gestion.turnos.dtos.auth.RegisterComercioRequest;
import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.repositories.ComercioRepository;
import com.gestion.turnos.security.JwtService;
import com.gestion.turnos.security.TenantPrincipal;

import java.text.Normalizer;
import java.util.Locale;

@Service
public class AuthService {

  private final ComercioRepository comercioRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final AuthenticationManager authenticationManager;

  public AuthService(
      ComercioRepository comercioRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      AuthenticationManager authenticationManager) {
    this.comercioRepository = comercioRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.authenticationManager = authenticationManager;
  }

  @Transactional
  public AuthResponse register(RegisterComercioRequest request) {
    String emailNormalizado = request.email().toLowerCase().trim();

    if (comercioRepository.existsByEmail(emailNormalizado)) {
      throw new IllegalArgumentException("El email ya se encuentra registrado.");
    }

    String slugUnico = generarSlugUnico(request.nombreComercial());

    Comercio comercio = Comercio.builder()
        .nombreComercial(request.nombreComercial().trim())
        .slugUrl(slugUnico)
        .telefonoNotificaciones(request.telefonoNotificaciones().trim())
        .email(emailNormalizado)
        .passwordHash(passwordEncoder.encode(request.password()))
        .build();

    comercio = comercioRepository.save(comercio);

    String token = jwtService.generateToken(comercio.getId(), comercio.getEmail());

    return new AuthResponse(
        token,
        comercio.getId(),
        comercio.getNombreComercial(),
        comercio.getSlugUrl(),
        comercio.getEmail());
  }

  @Transactional(readOnly = true)
  public AuthResponse login(LoginRequest request) {
    String emailNormalizado = request.email().toLowerCase().trim();

    Authentication auth = authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(emailNormalizado, request.password()));

    TenantPrincipal principal = (TenantPrincipal) auth.getPrincipal();
    Comercio comercio = comercioRepository.findById(principal.comercioId())
        .orElseThrow(() -> new IllegalStateException("Comercio no encontrado."));

    String token = jwtService.generateToken(comercio.getId(), comercio.getEmail());

    return new AuthResponse(
        token,
        comercio.getId(),
        comercio.getNombreComercial(),
        comercio.getSlugUrl(),
        comercio.getEmail());
  }

  private String generarSlugUnico(String nombreComercial) {
    String sinAcentos = Normalizer.normalize(nombreComercial, Normalizer.Form.NFD)
        .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");

    String baseSlug = sinAcentos
        .toLowerCase(Locale.ROOT)
        .replaceAll("[^a-z0-9]+", "-")
        .replaceAll("^-|-$", "");

    if (baseSlug.isBlank()) {
      baseSlug = "comercio";
    }

    String candidato = baseSlug;
    int contador = 2;
    while (comercioRepository.existsBySlugUrl(candidato)) {
      candidato = baseSlug + "-" + contador++;
    }
    return candidato;
  }
}