package com.helpdesk.service;

import com.helpdesk.dto.AdminTicketResponse;
import com.helpdesk.dto.TicketRequest;
import com.helpdesk.dto.TicketResponse;
import com.helpdesk.entity.Ticket;
import com.helpdesk.entity.User;
import com.helpdesk.exception.BadRequestException;
import com.helpdesk.exception.ResourceNotFoundException;
import com.helpdesk.repository.TicketRepository;
import com.helpdesk.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {
  private static final List<String> PRIORITIES = List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
  private static final List<String> CATEGORIES = List.of("NETWORK", "HARDWARE", "SOFTWARE", "ACCESS", "OTHER");
  private static final List<String> STATUSES = List.of("OPEN", "ASSIGNED", "IN_PROGRESS", "RESOLVED", "CLOSED", "ESCALATED");

  private final TicketRepository tickets;
  private final UserRepository users;

  public TicketService(TicketRepository tickets, UserRepository users) {
    this.tickets = tickets;
    this.users = users;
  }

  // ---- end-user operations: always scoped to the caller's own tickets ----

  @Transactional(readOnly = true)
  public List<TicketResponse> list(String email) {
    return tickets.findAllByUserIdOrderByCreatedAtDesc(user(email).getId()).stream().map(TicketResponse::from).toList();
  }

  @Transactional(readOnly = true)
  public TicketResponse get(String email, Long id) {
    return TicketResponse.from(owned(email, id));
  }

  @Transactional
  public TicketResponse create(String email, TicketRequest r) {
    Ticket t = new Ticket();
    t.setUser(user(email));
    apply(t, r, false);
    return TicketResponse.from(tickets.save(t));
  }

  @Transactional
  public TicketResponse update(String email, Long id, TicketRequest r) {
    Ticket t = owned(email, id);
    if (!t.getStatus().equals("OPEN")) {
      if (t.getStatus().equals("RESOLVED") && "CLOSED".equals(r.status())) { t.setStatus("CLOSED"); return TicketResponse.from(t); }
      throw new BadRequestException("Only open tickets can be edited");
    }
    apply(t, r, true);
    return TicketResponse.from(tickets.save(t));
  }

  @Transactional
  public void delete(String email, Long id) {
    Ticket t = owned(email,id); if (!t.getStatus().equals("OPEN")) throw new BadRequestException("Only open tickets can be deleted"); tickets.delete(t);
  }

  // ---- admin operations ----

  @Transactional(readOnly = true)
  public List<AdminTicketResponse> listAll() {
    return tickets.findAllWithUser().stream().map(AdminTicketResponse::from).toList();
  }

  @Transactional
  public AdminTicketResponse updateStatus(Long id, String status) {
    Ticket t = tickets.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
    transition(t, status, false);
    return AdminTicketResponse.from(tickets.save(t));
  }

  @Transactional
  public AdminTicketResponse assign(Long id, Long technicianId) {
    Ticket t = find(id);
    User tech = users.findById(technicianId).orElseThrow(() -> new ResourceNotFoundException("Technician not found"));
    if (tech.getRole() != com.helpdesk.entity.Role.TECHNICIAN || List.of("CLOSED","RESOLVED").contains(t.getStatus())) throw new BadRequestException("Invalid assignment");
    t.setAssignee(tech); t.setStatus("ASSIGNED"); return AdminTicketResponse.from(t);
  }
  @Transactional(readOnly=true)
  public List<AdminTicketResponse> assigned(String email) {
    Long id = user(email).getId();
    return tickets.findAllWithUser().stream().filter(t -> t.getAssignee()!=null && t.getAssignee().getId().equals(id)).map(AdminTicketResponse::from).toList();
  }
  @Transactional
  public AdminTicketResponse technicianStatus(String email, Long id, String status) {
    Ticket t = find(id);
    if (t.getAssignee()==null || !t.getAssignee().getId().equals(user(email).getId())) throw new ResourceNotFoundException("Ticket not found");
    transition(t,status,true); return AdminTicketResponse.from(t);
  }
  private Ticket find(Long id) { return tickets.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found")); }
  private void transition(Ticket t,String status,boolean tech) {
    String next=valid(status,STATUSES,"status");
    boolean allowed = switch(t.getStatus()) {
      case "OPEN" -> !tech && next.equals("ESCALATED");
      case "ASSIGNED" -> next.equals("IN_PROGRESS") || next.equals("ESCALATED");
      case "IN_PROGRESS" -> next.equals("RESOLVED") || next.equals("ESCALATED");
      case "RESOLVED" -> !tech && next.equals("CLOSED");
      default -> false;
    };
    if (!allowed) throw new BadRequestException("Invalid status transition");
    t.setStatus(next); if(next.equals("ESCALATED")) t.setPriority("CRITICAL");
  }
  // ---- helpers ----

  private User user(String email) {
    return users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
  }

  /** A ticket owned by someone else is reported as "not found" so its existence is not disclosed. */
  private Ticket owned(String email, Long id) {
    return tickets.findByIdAndUserId(id, user(email).getId())
        .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
  }

  private void apply(Ticket t, TicketRequest r, boolean update) {
    t.setTitle(r.title().trim());
    t.setDescription(r.description().trim());
    if (r.priority() != null && !r.priority().isBlank()) t.setPriority(valid(r.priority(), PRIORITIES, "priority"));
    else if (!update) t.setPriority("MEDIUM");
    if (r.category() != null && !r.category().isBlank()) t.setCategory(valid(r.category(), CATEGORIES, "category"));
    else if (!update) t.setCategory("OTHER");
    // New tickets always start OPEN; status can only be changed on update.
    if (update && r.status() != null && !r.status().equals(t.getStatus())) {
      if (t.getStatus().equals("RESOLVED") && r.status().equals("CLOSED")) t.setStatus("CLOSED");
      else throw new BadRequestException("Employees can only close resolved tickets");
    }
  }

  private static String valid(String value, List<String> allowed, String field) {
    String x = value.trim().toUpperCase(Locale.ROOT);
    if (!allowed.contains(x)) {
      throw new BadRequestException("Invalid " + field + ". Allowed values: " + String.join(", ", allowed));
    }
    return x;
  }
}
