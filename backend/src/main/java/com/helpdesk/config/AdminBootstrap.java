package com.helpdesk.config;

import com.helpdesk.entity.Role;
import com.helpdesk.entity.User;
import com.helpdesk.repository.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first ADMIN from ADMIN_EMAIL / ADMIN_PASSWORD if both are set and the email is unused. */
@Component
public class AdminBootstrap implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final String email;
  private final String password;

  public AdminBootstrap(
      UserRepository users,
      PasswordEncoder encoder,
      @Value("${app.admin.email:}") String email,
      @Value("${app.admin.password:}") String password) {
    this.users = users;
    this.encoder = encoder;
    this.email = email;
    this.password = password;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (email.isBlank() || password.isBlank()) return;
    if (password.length() < 8) throw new IllegalStateException("ADMIN_PASSWORD must be at least 8 characters");
    String normalized = email.trim().toLowerCase(Locale.ROOT);
    if (users.existsByEmail(normalized)) return;
    User admin = new User();
    admin.setName("Administrator");
    admin.setEmail(normalized);
    admin.setPassword(encoder.encode(password));
    admin.setRole(Role.ADMIN);
    users.save(admin);
    log.info("Created initial admin account {}", normalized);
  }
}
