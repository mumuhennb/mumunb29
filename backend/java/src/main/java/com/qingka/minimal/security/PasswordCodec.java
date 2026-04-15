package com.qingka.minimal.security;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

@Component
public class PasswordCodec {
  private static final Pattern BCRYPT_PATTERN = Pattern.compile("^\\$2[aby]\\$\\d\\d\\$.{53}$");
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

  public String hash(String rawPassword) {
    if (!StringUtils.hasText(rawPassword)) {
      throw new IllegalArgumentException("password is blank");
    }
    return encoder.encode(rawPassword);
  }

  public boolean matches(String rawPassword, String storedPassword) {
    if (!StringUtils.hasText(rawPassword) || !StringUtils.hasText(storedPassword)) {
      return false;
    }
    String stored = storedPassword.trim();
    if (isBcryptHash(stored)) {
      try {
        return encoder.matches(rawPassword, stored);
      } catch (Exception ignore) {
        return false;
      }
    }
    if (rawPassword.equals(stored)) {
      return true;
    }
    String inputMd5 = DigestUtils.md5DigestAsHex(rawPassword.getBytes(StandardCharsets.UTF_8));
    return inputMd5.equalsIgnoreCase(stored);
  }

  public boolean needsUpgrade(String storedPassword) {
    return !isBcryptHash(storedPassword);
  }

  private boolean isBcryptHash(String value) {
    return StringUtils.hasText(value) && BCRYPT_PATTERN.matcher(value.trim()).matches();
  }
}
