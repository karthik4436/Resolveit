package com.helpdesk.controller;

import com.helpdesk.dto.TicketRequest;
import com.helpdesk.dto.TicketResponse;
import com.helpdesk.service.TicketService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
  private final TicketService service;

  public TicketController(TicketService service) { this.service = service; }

  @GetMapping
  public List<TicketResponse> all(Authentication a) { return service.list(a.getName()); }

  @GetMapping("/{id}")
  public TicketResponse one(Authentication a, @PathVariable Long id) { return service.get(a.getName(), id); }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public TicketResponse create(Authentication a, @Valid @RequestBody TicketRequest r) {
    return service.create(a.getName(), r);
  }

  @PutMapping("/{id}")
  public TicketResponse update(Authentication a, @PathVariable Long id, @Valid @RequestBody TicketRequest r) {
    return service.update(a.getName(), id, r);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(Authentication a, @PathVariable Long id) { service.delete(a.getName(), id); }
}
