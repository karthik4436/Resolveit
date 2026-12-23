package com.helpdesk.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
  private static final String SECRET = "unit-test-secret-key-with-more-than-32-bytes";

  @Test
  void roundTripReturnsSubject() {
    JwtService s = new JwtService(SECRET, 60_000);
    assertEquals("a@b.com", s.extractEmail(s.generate("a@b.com")));
  }

  @Test
  void expiredTokenIsRejected() {
    JwtService s = new JwtService(SECRET, -1_000);
    String token = s.generate("a@b.com");
    assertThrows(ExpiredJwtException.class, () -> s.extractEmail(token));
  }

  @Test
  void tokenSignedWithOtherKeyIsRejected() {
    JwtService other = new JwtService("another-secret-key-with-more-than-32-bytes!", 60_000);
    JwtService s = new JwtService(SECRET, 60_000);
    assertThrows(JwtException.class, () -> s.extractEmail(other.generate("a@b.com")));
  }

  @Test
  void tamperedAndGarbageTokensAreRejected() {
    JwtService s = new JwtService(SECRET, 60_000);
    String token = s.generate("a@b.com");
    assertThrows(JwtException.class, () -> s.extractEmail(token.substring(0, token.length() - 2) + "xx"));
    assertThrows(JwtException.class, () -> s.extractEmail("not-a-jwt"));
  }

  @Test
  void shortSecretFailsFast() {
    assertThrows(IllegalStateException.class, () -> new JwtService("short", 60_000));
  }
}
