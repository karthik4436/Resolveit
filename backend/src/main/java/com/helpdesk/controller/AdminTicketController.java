package com.helpdesk.controller;

import com.helpdesk.dto.AdminTicketResponse;
import com.helpdesk.dto.StatusUpdateRequest;
import com.helpdesk.service.TicketService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** ADMIN-only (enforced in SecurityConfig for /api/admin/**). */
@RestController
@RequestMapping("/api/admin/tickets")
public class AdminTicketController {
  private final TicketService service;

  public AdminTicketController(TicketService service) { this.service = service; }

  @GetMapping
  public List<AdminTicketResponse> all() { return service.listAll(); }

  @PutMapping("/{id}/status")
  public AdminTicketResponse status(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest r) {
    return service.updateStatus(id, r.status());
  }
}
