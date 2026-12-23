package com.helpdesk.dto;
import jakarta.validation.constraints.*;
public record TicketRequest(@NotBlank @Size(max=180) String title,@NotBlank @Size(max=3000) String description,String priority,String category,String status) {}
