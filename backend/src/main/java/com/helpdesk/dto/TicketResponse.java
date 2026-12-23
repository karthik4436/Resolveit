package com.helpdesk.dto;

import com.helpdesk.entity.Ticket;
import java.time.LocalDateTime;

public record TicketResponse(
    Long id,
    String title,
    String description,
    String priority,
    String category,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {

  public static TicketResponse from(Ticket t) {
    return new TicketResponse(
        t.getId(), t.getTitle(), t.getDescription(), t.getPriority(),
        t.getCategory(), t.getStatus(), t.getCreatedAt(), t.getUpdatedAt());
  }
}
