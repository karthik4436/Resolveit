package com.helpdesk.service;

import com.helpdesk.dto.AuthRequest;
import com.helpdesk.dto.AuthResponse;
import com.helpdesk.dto.RegisterRequest;
import com.helpdesk.entity.Role;
import com.helpdesk.entity.User;
import com.helpdesk.exception.DuplicateResourceException;
import com.helpdesk.repository.UserRepository;
import com.helpdesk.security.JwtService;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final JwtService jwt;
  /** Compared against when the email is unknown so response time does not reveal which emails exist. */
  private final String dummyHash;

  public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
    this.users = users;
    this.encoder = encoder;
    this.jwt = jwt;
    this.dummyHash = encoder.encode("not-a-real-password");
  }

  @Transactional
  public AuthResponse register(RegisterRequest r) {
    String email = normalize(r.email());
    if (users.existsByEmail(email)) throw new DuplicateResourceException("Email is already registered");
    User u = new User();
    u.setName(r.name().trim());
    u.setEmail(email);
    u.setPassword(encoder.encode(r.password()));
    u.setRole(Role.USER); // self-registration can never create privileged accounts
    try {
      users.saveAndFlush(u);
    } catch (DataIntegrityViolationException e) { // concurrent registration with the same email
      throw new DuplicateResourceException("Email is already registered");
    }
    return response(u);
  }

  @Transactional(readOnly = true)
  public AuthResponse login(AuthRequest r) {
    User u = users.findByEmail(normalize(r.email())).orElse(null);
    boolean matches = encoder.matches(r.password(), u != null ? u.getPassword() : dummyHash);
    if (u == null || !matches) throw new BadCredentialsException("Invalid email or password");
    return response(u);
  }

  private static String normalize(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  private AuthResponse response(User u) {
    return new AuthResponse(jwt.generate(u.getEmail()), u.getId(), u.getName(), u.getEmail(), u.getRole().name());
  }
}
