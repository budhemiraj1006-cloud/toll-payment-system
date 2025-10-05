package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.entity.SupportTicket;
import com.example.toll_plaza_system.entity.TicketAttachment;
import com.example.toll_plaza_system.entity.TicketResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment, Long> {

    // Find attachments by ticket
    List<TicketAttachment> findBySupportTicketAndIsDeletedFalseOrderByUploadedAtDesc(SupportTicket supportTicket);

    // Find attachments by response
    List<TicketAttachment> findByTicketResponseAndIsDeletedFalseOrderByUploadedAtDesc(TicketResponse ticketResponse);

    // Find all attachments for ticket (including response attachments)
    @Query("SELECT a FROM TicketAttachment a WHERE " +
           "(a.supportTicket = :ticket OR a.ticketResponse.supportTicket = :ticket) AND " +
           "a.isDeleted = false ORDER BY a.uploadedAt DESC")
    List<TicketAttachment> findAllAttachmentsByTicket(@Param("ticket") SupportTicket supportTicket);

    // Count attachments by ticket
    long countBySupportTicketAndIsDeletedFalse(SupportTicket supportTicket);

    // Find by stored filename
    TicketAttachment findByStoredFilenameAndIsDeletedFalse(String storedFilename);
}