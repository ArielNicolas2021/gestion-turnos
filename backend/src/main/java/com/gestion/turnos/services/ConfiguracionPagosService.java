package com.gestion.turnos.services;

import com.gestion.turnos.dtos.configuracion.ConfiguracionPagosResponse;
import com.gestion.turnos.dtos.configuracion.ConfigurarPagosRequest;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.models.enums.PasarelaPago;
import com.gestion.turnos.repositories.ComercioRepository;
import com.gestion.turnos.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestiona la vinculación y validación de credenciales de Mercado Pago por
 * comercio (RN-08).
 * Garantiza que cada local configure su propia cuenta receptora sin
 * intermediarios.
 */
@Service
public class ConfiguracionPagosService {

  private final ComercioRepository comercioRepository;
  private final MercadoPagoValidationClient mpValidationClient;
  private final TenantContext tenantContext;

  public ConfiguracionPagosService(
      ComercioRepository comercioRepository,
      MercadoPagoValidationClient mpValidationClient,
      TenantContext tenantContext) {
    this.comercioRepository = comercioRepository;
    this.mpValidationClient = mpValidationClient;
    this.tenantContext = tenantContext;
  }

  /**
   * Consulta el estado actual de vinculación de pagos del comercio autenticado.
   * Nunca expone el Access Token completo por seguridad.
   */
  @Transactional(readOnly = true)
  public ConfiguracionPagosResponse obtenerEstadoPagos() {
    Long comercioId = tenantContext.getCurrentComercioId();
    Comercio comercio = comercioRepository.findById(comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Comercio no encontrado."));

    if (!comercio.tieneMercadoPagoConfigurado()) {
      return new ConfiguracionPagosResponse(
          false,
          comercio.getPasarelaActiva(),
          null,
          null,
          null,
          null,
          "Aún no vinculaste una cuenta de Mercado Pago.");
    }

    return new ConfiguracionPagosResponse(
        true,
        comercio.getPasarelaActiva(),
        comercio.getMpPublicKey(),
        enmascararToken(comercio.getMpAccessToken()),
        null,
        null,
        "Cuenta de Mercado Pago vinculada y activa.");
  }

  /**
   * Valida las credenciales contra la API oficial de Mercado Pago y las persiste
   * encriptadas (AES-256-GCM vía CryptoConverter) en el registro del comercio.
   */
  @Transactional
  public ConfiguracionPagosResponse guardarYValidarCredenciales(ConfigurarPagosRequest request) {
    String accessToken = request.mpAccessToken().trim();
    String publicKey = request.mpPublicKey().trim();

    validarFormatoCredenciales(accessToken, publicKey);

    // 1. Validación remota contra Mercado Pago (/users/me) antes de persistir
    MercadoPagoValidationClient.MercadoPagoAccountInfo cuentaVerificada = mpValidationClient
        .validarAccessToken(accessToken);

    // 2. Obtener comercio autenticado desde el JWT (Multi-Tenant)
    Long comercioId = tenantContext.getCurrentComercioId();
    Comercio comercio = comercioRepository.findById(comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Comercio no encontrado."));

    // 3. Asignar valores; JPA los encriptará automáticamente al hacer commit
    comercio.setPasarelaActiva(PasarelaPago.MERCADO_PAGO);
    comercio.setMpAccessToken(accessToken);
    comercio.setMpPublicKey(publicKey);
    comercioRepository.save(comercio);

    return new ConfiguracionPagosResponse(
        true,
        PasarelaPago.MERCADO_PAGO,
        publicKey,
        enmascararToken(accessToken),
        cuentaVerificada.userId(),
        cuentaVerificada.nickname(),
        "Credenciales verificadas y vinculadas correctamente a la cuenta: " + cuentaVerificada.nickname());
  }

  private void validarFormatoCredenciales(String accessToken, String publicKey) {
    boolean prefijoTokenValido = accessToken.startsWith("APP_USR-") || accessToken.startsWith("TEST-");
    boolean prefijoPublicKeyValido = publicKey.startsWith("APP_USR-") || publicKey.startsWith("TEST-");

    if (!prefijoTokenValido || !prefijoPublicKeyValido) {
      throw new IllegalArgumentException(
          "Las credenciales deben corresponder a Mercado Pago (prefijo APP_USR- o TEST-).");
    }
    if (accessToken.equals(publicKey)) {
      throw new IllegalArgumentException(
          "El Access Token y la Public Key no pueden ser idénticos.");
    }
  }

  /**
   * Oculta la parte central del token dejando visibles solo el prefijo y los
   * últimos 4 caracteres.
   */
  private String enmascararToken(String token) {
    if (token == null || token.length() <= 12) {
      return "****";
    }
    return token.substring(0, 8) + "****" + token.substring(token.length() - 4);
  }
}