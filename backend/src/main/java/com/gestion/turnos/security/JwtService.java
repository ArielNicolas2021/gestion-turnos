package com.gestion.turnos.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtService {

  private final SecretKey secretKey;
  private final long expirationHours;

  public JwtService(
      @Value("${security.jwt.secret}") String base64Secret,
      @Value("${security.jwt.expiration-hours:24}") long expirationHours) {
    this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
    this.expirationHours = expirationHours;
  }

  public String generateToken(Long comercioId, String email) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(email)
        .claim("comercioId", comercioId)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(expirationHours, ChronoUnit.HOURS)))
        .signWith(secretKey)
        .compact();
  }

  public Claims extractAllClaims(String token) {
    return Jwts.parser()
        .verifyWith(secretKey)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }
}