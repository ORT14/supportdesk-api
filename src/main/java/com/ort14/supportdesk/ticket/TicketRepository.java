package com.ort14.supportdesk.ticket;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    /** Carga solicitante y asignado en la misma consulta para evitar el problema N+1. */
    @Override
    @EntityGraph(attributePaths = {"requester", "assignee"})
    Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"requester", "assignee"})
    Optional<Ticket> findWithUsersById(Long id);

    @Query("select t.status as status, count(t) as total from Ticket t group by t.status")
    List<StatusCount> countByStatus();

    interface StatusCount {
        TicketStatus getStatus();

        long getTotal();
    }
}
