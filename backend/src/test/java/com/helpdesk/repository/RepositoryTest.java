package com.helpdesk.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.helpdesk.entity.Ticket;
import com.helpdesk.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class RepositoryTest {
  @Autowired UserRepository users;
  @Autowired TicketRepository tickets;

  private User user(String email) {
    User u = new User();
    u.setName("N");
    u.setEmail(email);
    u.setPassword("hash");
    return users.saveAndFlush(u);
  }

  private Ticket ticket(User owner, String title) {
    Ticket t = new Ticket();
    t.setUser(owner);
    t.setTitle(title);
    t.setDescription("d");
    return tickets.saveAndFlush(t);
  }

  @Test
  void duplicateEmailViolatesUniqueConstraint() {
    user("dup@x.com");
    assertThrows(DataIntegrityViolationException.class, () -> user("dup@x.com"));
  }

  @Test
  void findByEmailAndExistsByEmail() {
    user("a@x.com");
    assertTrue(users.existsByEmail("a@x.com"));
    assertFalse(users.existsByEmail("b@x.com"));
    assertTrue(users.findByEmail("a@x.com").isPresent());
  }

  @Test
  void ticketLookupIsScopedToOwner() {
    User a = user("a@x.com");
    User b = user("b@x.com");
    Ticket t = ticket(a, "mine");
    assertTrue(tickets.findByIdAndUserId(t.getId(), a.getId()).isPresent());
    assertTrue(tickets.findByIdAndUserId(t.getId(), b.getId()).isEmpty());
    assertEquals(1, tickets.findAllByUserIdOrderByCreatedAtDesc(a.getId()).size());
    assertEquals(0, tickets.findAllByUserIdOrderByCreatedAtDesc(b.getId()).size());
  }

  @Test
  void defaultsAndTimestampsAreSet() {
    Ticket t = ticket(user("a@x.com"), "x");
    assertEquals("OPEN", t.getStatus());
    assertEquals("MEDIUM", t.getPriority());
    assertEquals("OTHER", t.getCategory());
    assertTrue(t.getCreatedAt() != null && t.getUpdatedAt() != null);
  }

  @Test
  void adminQueryFetchesOwners() {
    ticket(user("a@x.com"), "1");
    ticket(user("b@x.com"), "2");
    var all = tickets.findAllWithUser();
    assertEquals(2, all.size());
    assertTrue(all.stream().map(t -> t.getUser().getEmail()).toList().containsAll(java.util.List.of("a@x.com", "b@x.com")));
  }
}
