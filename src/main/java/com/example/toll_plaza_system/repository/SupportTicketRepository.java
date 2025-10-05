package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.entity.SupportTicket;
import com.example.toll_plaza_system.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long>, JpaSpecificationExecutor<SupportTicket> {

    // Find by ticket number
    Optional<SupportTicket> findByTicketNumber(String ticketNumber);

    // Find tickets by user
    List<SupportTicket> findByUserOrderByCreatedAtDesc(User user);
    Page<SupportTicket> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    // Find tickets by status
    List<SupportTicket> findByStatusOrderByCreatedAtDesc(SupportTicket.TicketStatus status);
    Page<SupportTicket> findByStatusOrderByCreatedAtDesc(SupportTicket.TicketStatus status, Pageable pageable);

    // Find tickets by priority
    List<SupportTicket> findByPriorityOrderByCreatedAtDesc(SupportTicket.TicketPriority priority);
    Page<SupportTicket> findByPriorityOrderByCreatedAtDesc(SupportTicket.TicketPriority priority, Pageable pageable);

    // Find tickets by category
    List<SupportTicket> findByProblemCategoryOrderByCreatedAtDesc(String problemCategory);
    Page<SupportTicket> findByProblemCategoryOrderByCreatedAtDesc(String problemCategory, Pageable pageable);

    // Find active tickets for user
    @Query("SELECT t FROM SupportTicket t WHERE t.user = :user AND t.status IN ('OPEN', 'IN_PROGRESS', 'PENDING_USER_RESPONSE') ORDER BY t.createdAt DESC")
    List<SupportTicket> findActiveTicketsByUser(@Param("user") User user);

    // Find tickets by user and status
    List<SupportTicket> findByUserAndStatusOrderByCreatedAtDesc(User user, SupportTicket.TicketStatus status);

    // Search tickets by keyword (exclude test users)
    @Query("SELECT t FROM SupportTicket t WHERE " +
           "(:keyword = '' OR " +
           "LOWER(t.problemTitle) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(t.problemDescription) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(t.ticketNumber) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006') " +
           "ORDER BY t.createdAt DESC")
    Page<SupportTicket> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    // Search user tickets by keyword
    @Query("SELECT t FROM SupportTicket t WHERE t.user = :user AND " +
           "(LOWER(t.problemTitle) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(t.problemDescription) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(t.ticketNumber) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY t.createdAt DESC")
    Page<SupportTicket> searchUserTicketsByKeyword(@Param("user") User user, @Param("keyword") String keyword, Pageable pageable);

    // Count tickets by status
    long countByStatus(SupportTicket.TicketStatus status);

    // Count tickets by user
    long countByUser(User user);

    // Count active tickets (exclude test users)
    @Query("SELECT COUNT(t) FROM SupportTicket t WHERE t.status IN ('OPEN', 'IN_PROGRESS', 'PENDING_USER_RESPONSE') " +
           "AND t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006')")
    long countActiveTickets();

    // Count tickets created today (exclude test users)
    @Query("SELECT COUNT(t) FROM SupportTicket t WHERE t.createdAt >= :startOfDay AND t.createdAt < :endOfDay " +
           "AND t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006')")
    long countTicketsInDateRange(@Param("startOfDay") LocalDateTime startOfDay, @Param("endOfDay") LocalDateTime endOfDay);

    // Find tickets created within date range
    @Query("SELECT t FROM SupportTicket t WHERE t.createdAt BETWEEN :startDate AND :endDate ORDER BY t.createdAt DESC")
    List<SupportTicket> findTicketsByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Find overdue tickets (open for more than specified hours)
    @Query("SELECT t FROM SupportTicket t WHERE t.status IN ('OPEN', 'IN_PROGRESS') AND " +
           "t.createdAt < :overdueTime ORDER BY t.createdAt ASC")
    List<SupportTicket> findOverdueTickets(@Param("overdueTime") LocalDateTime overdueTime);

    // Find tickets with no responses
    @Query("SELECT t FROM SupportTicket t LEFT JOIN t.responses r WHERE r.responseId IS NULL AND " +
           "t.status = 'OPEN' ORDER BY t.createdAt ASC")
    List<SupportTicket> findTicketsWithNoResponses();

    // Find tickets by transaction ID
    List<SupportTicket> findByTransactionIdOrderByCreatedAtDesc(String transactionId);

    // Dashboard statistics queries (exclude test users)
    @Query("SELECT " +
           "COUNT(CASE WHEN t.status = 'OPEN' THEN 1 END) as openCount, " +
           "COUNT(CASE WHEN t.status = 'IN_PROGRESS' THEN 1 END) as inProgressCount, " +
           "COUNT(CASE WHEN t.status = 'PENDING_USER_RESPONSE' THEN 1 END) as pendingCount, " +
           "COUNT(CASE WHEN t.status = 'RESOLVED' THEN 1 END) as resolvedCount " +
           "FROM SupportTicket t WHERE t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006')")
    Object[] getTicketStatistics();

    // User dashboard statistics
    @Query("SELECT " +
           "COUNT(CASE WHEN t.status = 'OPEN' THEN 1 END) as openCount, " +
           "COUNT(CASE WHEN t.status = 'IN_PROGRESS' THEN 1 END) as inProgressCount, " +
           "COUNT(CASE WHEN t.status = 'PENDING_USER_RESPONSE' THEN 1 END) as pendingCount, " +
           "COUNT(CASE WHEN t.status = 'RESOLVED' THEN 1 END) as resolvedCount " +
           "FROM SupportTicket t WHERE t.user = :user")
    Object[] getUserTicketStatistics(@Param("user") User user);

    // Get all real user tickets (exclude test users)
    @Query("SELECT t FROM SupportTicket t WHERE t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006') " +
           "ORDER BY t.createdAt DESC")
    Page<SupportTicket> findAllRealUserTickets(Pageable pageable);

    // Get next ticket number sequence
    @Query("SELECT MAX(CAST(SUBSTRING(t.ticketNumber, 4) AS int)) FROM SupportTicket t WHERE t.ticketNumber LIKE 'TPS%'")
    Integer getMaxTicketNumber();
}