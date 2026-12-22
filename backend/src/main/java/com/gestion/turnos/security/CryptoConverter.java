package com.gestion.turnos.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Conversor JPA que encripta automáticamente atributos sensibles antes de
 * guardarlos en MySQL
 * y los desencripta al leerlos en memoria utilizando AES-256-GCM con IV
 * aleatorio.
 *
 * Garantiza que el mpAccessToken y mpPublicKey de cada comercio nunca queden en
 * texto plano
 * en la base de datos ni en respaldos SQL (RN-08).
 */
@Component
@Converter
public class CryptoConverter implements AttributeConverter<String, String> {

  private static final String ALGORITHM = "AES/GCM/NoPadding";
  private static final int GCM_IV_LENGTH = 12; // 96 bits recomendados por NIST para GCM
  private static final int GCM_TAG_LENGTH = 128; // Tag de autenticación de 128 bits

  private final SecretKey secretKey;
  private final SecureRandom secureRandom = new SecureRandom();

  public CryptoConverter(@Value("${security.crypto.secret-key}") String base64Key) {
    byte[] keyBytes = Base64.getDecoder().decode(base64Key);
    if (keyBytes.length != 32) {
      throw new IllegalStateException(
          "La clave security.crypto.secret-key debe tener exactamente 32 bytes (256 bits) en Base64.");
    }
    this.secretKey = new SecretKeySpec(keyBytes, "AES");
  }

  @Override
  public String convertToDatabaseColumn(String attribute) {
    if (attribute == null || attribute.isBlank()) {
      return null;
    }
    try {
      byte[] iv = new byte[GCM_IV_LENGTH];
      secureRandom.nextBytes(iv);

      Cipher cipher = Cipher.getInstance(ALGORITHM);
      cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

      byte[] cipherText = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));

      // Empaquetamos [IV (12 bytes) + Texto Cifrado + Tag GCM] en un único String
      // Base64
      ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + cipherText.length);
      byteBuffer.put(iv);
      byteBuffer.put(cipherText);

      return Base64.getEncoder().encodeToString(byteBuffer.array());
    } catch (Exception ex) {
      throw new IllegalStateException("Error al encriptar credenciales sensibles para la base de datos.", ex);
    }
  }

  @Override
  public String convertToEntityAttribute(String dbData) {
    if (dbData == null || dbData.isBlank()) {
      return null;
    }
    try {
      byte[] decoded = Base64.getDecoder().decode(dbData);
      ByteBuffer byteBuffer = ByteBuffer.wrap(decoded);

      byte[] iv = new byte[GCM_IV_LENGTH];
      byteBuffer.get(iv);

      byte[] cipherText = new byte[byteBuffer.remaining()];
      byteBuffer.get(cipherText);

      Cipher cipher = Cipher.getInstance(ALGORITHM);
      cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

      byte[] plainText = cipher.doFinal(cipherText);
      return new String(plainText, StandardCharsets.UTF_8);
    } catch (Exception ex) {
      throw new IllegalStateException("Error al desencriptar credenciales desde la base de datos.", ex);
    }
  }
}