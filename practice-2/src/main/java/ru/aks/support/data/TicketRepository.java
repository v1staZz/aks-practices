package ru.aks.support.data;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    @EntityGraph(attributePaths = "team")
    List<Ticket> findAllByOrderByIdAsc();

    boolean existsByTeam_Id(long teamId);
}
