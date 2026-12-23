package com.helpdesk.dto;

import com.helpdesk.entity.Ticket;
import java.time.LocalDateTime;

public record AdminTicketResponse(
    Long id,
    String title,
    String description,
    String priority,
    String category,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Long ownerId,
    String ownerName,
    String ownerEmail, Long assigneeId) {

  public static AdminTicketResponse from(Ticket t) {
    return new AdminTicketResponse(
        t.getId(), t.getTitle(), t.getDescription(), t.getPriority(), t.getCategory(),
        t.getStatus(), t.getCreatedAt(), t.getUpdatedAt(),
        t.getUser().getId(), t.getUser().getName(), t.getUser().getEmail(), t.getAssignee() == null ? null : t.getAssignee().getId());
  }
}
