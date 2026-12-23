package com.helpdesk.repository;

import com.helpdesk.entity.Ticket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
  List<Ticket> findAllByUserIdOrderByCreatedAtDesc(Long userId);

  Optional<Ticket> findByIdAndUserId(Long id, Long userId);

  /** Admin listing; fetch-joins the owner so no lazy loading is needed outside the query. */
  @Query("select t from Ticket t join fetch t.user order by t.createdAt desc, t.id desc")
  List<Ticket> findAllWithUser();
}
