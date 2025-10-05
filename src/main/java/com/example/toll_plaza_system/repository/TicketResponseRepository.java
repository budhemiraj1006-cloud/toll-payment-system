package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.entity.SupportTicket;
import com.example.toll_plaza_system.entity.TicketResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketResponseRepository extends JpaRepository<TicketResponse, Long> {

    // Find responses by ticket ordered by creation date
    List<TicketResponse> findBySupportTicketOrderByCreatedAtAsc(SupportTicket supportTicket);

    // Find responses by ticket and response type
    List<TicketResponse> findBySupportTicketAndResponseTypeOrderByCreatedAtAsc(
        SupportTicket supportTicket, TicketResponse.ResponseType responseType);

    // Find non-internal responses for user view
    @Query("SELECT r FROM TicketResponse r WHERE r.supportTicket = :ticket AND r.isInternalNote = false ORDER BY r.createdAt ASC")
    List<TicketResponse> findPublicResponsesByTicket(@Param("ticket") SupportTicket supportTicket);

    // Count responses by ticket
    long countBySupportTicket(SupportTicket supportTicket);

    // Count admin responses by ticket
    long countBySupportTicketAndResponseType(SupportTicket supportTicket, TicketResponse.ResponseType responseType);

    // Find latest response for ticket
    @Query("SELECT r FROM TicketResponse r WHERE r.supportTicket = :ticket ORDER BY r.createdAt DESC LIMIT 1")
    TicketResponse findLatestResponseByTicket(@Param("ticket") SupportTicket supportTicket);
}