package com.example.toll_plaza_system.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.entity.TollPlaza;
import com.tollplaza.management.entity.Administrator;

@Repository
public interface TollPlazaRepository extends JpaRepository<TollPlaza, Long> {
    
    // ========== BASIC SEARCH METHODS ==========
    List<TollPlaza> findByLocation(String location);
    
    // Find first active toll plaza for auto-assignment
    Optional<TollPlaza> findFirstByIsActiveTrueOrderByIdAsc();
    
    List<TollPlaza> findByNameContainingIgnoreCase(String name);
    
    // ========== STATE-BASED QUERIES ==========
    List<TollPlaza> findByState(String state);
    List<TollPlaza> findByStateAndIsActiveTrue(String state);
    
    @Query("SELECT DISTINCT tp.state FROM TollPlaza tp WHERE tp.state IS NOT NULL AND tp.isActive = true ORDER BY tp.state")
    List<String> findDistinctActiveStates();
    
    @Query("SELECT DISTINCT tp.state FROM TollPlaza tp WHERE tp.state IS NOT NULL ORDER BY tp.state")
    List<String> findDistinctStates();
    
    // Find by location containing (case insensitive)
    List<TollPlaza> findByLocationContainingIgnoreCase(String location);
    List<TollPlaza> findByHighway(String highway);
    
    // ========== ACTIVE/INACTIVE QUERIES ==========
    List<TollPlaza> findByIsActiveTrue();
    List<TollPlaza> findByIsActiveFalse();
    List<TollPlaza> findByIsActiveTrueOrderByNameAsc();
    Page<TollPlaza> findByIsActiveTrue(Pageable pageable);
    
    // Active search methods
    List<TollPlaza> findByLocationContainingIgnoreCaseAndIsActiveTrue(String location);
    List<TollPlaza> findByNameContainingIgnoreCaseAndIsActiveTrue(String name);
    List<TollPlaza> findByHighwayAndIsActiveTrue(String highway);
    
    // ========== ADMINISTRATOR-BASED QUERIES ==========
    List<TollPlaza> findByAdministrator(Administrator administrator);
    List<TollPlaza> findByAdministratorAndIsActiveTrue(Administrator administrator);
    
    @Query("SELECT tp FROM TollPlaza tp WHERE tp.administrator.adminId = :adminId")
    List<TollPlaza> findByAdministratorId(@Param("adminId") Long adminId);
    
    @Query("SELECT tp FROM TollPlaza tp WHERE tp.administrator.adminId = :adminId AND tp.isActive = true")
    List<TollPlaza> findActiveByAdministratorId(@Param("adminId") Long adminId);
    
    // ========== ENHANCED QUERIES WITH FETCH JOINS ==========
    @Query("SELECT tp FROM TollPlaza tp LEFT JOIN FETCH tp.administrator WHERE tp.id = :id")
    Optional<TollPlaza> findByIdWithAdministrator(@Param("id") Long id);
    
    @Query("SELECT DISTINCT tp FROM TollPlaza tp LEFT JOIN FETCH tp.administrator")
    List<TollPlaza> findAllWithAdministrator();
    
    @Query("SELECT DISTINCT tp FROM TollPlaza tp " +
           "LEFT JOIN FETCH tp.administrator " +
           "WHERE tp.isActive = true")
    List<TollPlaza> findAllActiveWithAdministrator();
    
    @Query("SELECT DISTINCT tp FROM TollPlaza tp " +
           "LEFT JOIN FETCH tp.tollRates tr " +
           "WHERE tp.id = :id")
    Optional<TollPlaza> findByIdWithTollRates(@Param("id") Long id);
    
    @Query("SELECT DISTINCT tp FROM TollPlaza tp " +
           "LEFT JOIN FETCH tp.tollRates tr " +
           "LEFT JOIN FETCH tp.administrator " +
           "WHERE tp.id = :id")
    Optional<TollPlaza> findByIdWithComplete(@Param("id") Long id);
    
    // ========== LOCATION AND HIGHWAY COMBINATION ==========
    List<TollPlaza> findByLocationContainingIgnoreCaseAndHighway(String location, String highway);
    List<TollPlaza> findByLocationContainingIgnoreCaseAndHighwayAndIsActiveTrue(String location, String highway);
    
    // ========== DATE-BASED QUERIES ==========
    @Query("SELECT tp FROM TollPlaza tp WHERE tp.createdAt >= :startDate AND tp.createdAt <= :endDate")
    List<TollPlaza> findByCreatedAtBetween(@Param("startDate") LocalDateTime startDate, 
                                          @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT tp FROM TollPlaza tp WHERE tp.updatedAt >= :since")
    List<TollPlaza> findRecentlyUpdated(@Param("since") LocalDateTime since);
    
    // ========== COUNT QUERIES FOR STATISTICS ==========
    @Query("SELECT COUNT(tp) FROM TollPlaza tp WHERE tp.administrator.adminId = :adminId")
    long countByAdministratorId(@Param("adminId") Long adminId);
    
    @Query("SELECT COUNT(tp) FROM TollPlaza tp WHERE tp.administrator.adminId = :adminId AND tp.isActive = true")
    long countActiveByAdministratorId(@Param("adminId") Long adminId);
    
    @Query("SELECT COUNT(tp) FROM TollPlaza tp WHERE tp.highway = :highway")
    long countByHighway(@Param("highway") String highway);
    
    @Query("SELECT COUNT(tp) FROM TollPlaza tp WHERE tp.highway = :highway AND tp.isActive = true")
    long countActiveByHighway(@Param("highway") String highway);
    
    @Query("SELECT COUNT(tp) FROM TollPlaza tp WHERE tp.state = :state")
    long countByState(@Param("state") String state);
    
    @Query("SELECT COUNT(tp) FROM TollPlaza tp WHERE tp.state = :state AND tp.isActive = true")
    long countActiveByState(@Param("state") String state);
    
    long countByIsActiveTrue();
    long countByIsActiveFalse();
    
    // ========== TOLL RATE RELATED QUERIES ==========
    @Query("SELECT DISTINCT tp FROM TollPlaza tp " +
           "INNER JOIN tp.tollRates tr " +
           "WHERE tr.isActive = true")
    List<TollPlaza> findActiveTollPlazas();
    
    @Query("SELECT DISTINCT tp FROM TollPlaza tp " +
           "LEFT JOIN tp.tollRates tr " +
           "WHERE tp.isActive = true AND (tr IS NULL OR SIZE(tp.tollRates) = 0)")
    List<TollPlaza> findActiveTollPlazasWithoutTollRates();
    
    @Query("SELECT tp FROM TollPlaza tp WHERE SIZE(tp.tollRates) >= :minRates")
    List<TollPlaza> findTollPlazasWithMinimumRates(@Param("minRates") int minRates);
    
    // ========== BATCH OPERATIONS ==========
    @Modifying
    @Transactional
    @Query("UPDATE TollPlaza tp SET tp.isActive = false WHERE tp.id IN :ids")
    void deactivateTollPlazasByIds(@Param("ids") List<Long> ids);
    
    @Modifying
    @Transactional
    @Query("UPDATE TollPlaza tp SET tp.isActive = true WHERE tp.id IN :ids")
    void activateTollPlazasByIds(@Param("ids") List<Long> ids);
    
    @Modifying
    @Transactional
    @Query("UPDATE TollPlaza tp SET tp.administrator = :newAdmin WHERE tp.administrator = :oldAdmin")
    void reassignTollPlazas(@Param("oldAdmin") Administrator oldAdmin, 
                           @Param("newAdmin") Administrator newAdmin);
    
    // ========== SEARCH WITH PAGINATION ==========
    Page<TollPlaza> findByLocationContainingIgnoreCaseAndIsActiveTrue(String location, Pageable pageable);
    Page<TollPlaza> findByNameContainingIgnoreCaseAndIsActiveTrue(String name, Pageable pageable);
    Page<TollPlaza> findByHighwayAndIsActiveTrue(String highway, Pageable pageable);
    
    // ========== DASHBOARD/REPORTING QUERIES ==========
    @Query("SELECT tp.highway, COUNT(tp) FROM TollPlaza tp WHERE tp.isActive = true GROUP BY tp.highway")
    List<Object[]> getTollPlazaCountByHighway();
    
    @Query("SELECT a.name, COUNT(tp) FROM TollPlaza tp " +
           "JOIN tp.administrator a " +
           "WHERE tp.isActive = true " +
           "GROUP BY a.adminId, a.name " +
           "ORDER BY COUNT(tp) DESC")
    List<Object[]> getTollPlazaCountByAdministrator();
    
    @Query("SELECT function('date', tp.createdAt), COUNT(tp) FROM TollPlaza tp " +
           "WHERE tp.createdAt >= :startDate " +
           "GROUP BY function('date', tp.createdAt) " +
           "ORDER BY function('date', tp.createdAt)")
    List<Object[]> getTollPlazaCreationStats(@Param("startDate") LocalDateTime startDate);
    
    // ========== EXISTS CHECKS ==========
    boolean existsByNameIgnoreCaseAndIsActiveTrue(String name);
    boolean existsByLocationIgnoreCaseAndHighwayIgnoreCaseAndIsActiveTrue(String location, String highway);
    
    // ========== CUSTOM FINDER METHODS ==========
    @Query("SELECT tp FROM TollPlaza tp WHERE " +
           "(:name IS NULL OR LOWER(tp.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:location IS NULL OR LOWER(tp.location) LIKE LOWER(CONCAT('%', :location, '%'))) AND " +
           "(:highway IS NULL OR tp.highway = :highway) AND " +
           "(:adminId IS NULL OR tp.administrator.adminId = :adminId) AND " +
           "tp.isActive = true")
    List<TollPlaza> findByMultipleCriteria(@Param("name") String name,
                                          @Param("location") String location, 
                                          @Param("highway") String highway,
                                          @Param("adminId") Long adminId);
    
    @Query("SELECT tp FROM TollPlaza tp WHERE " +
           "(:name IS NULL OR LOWER(tp.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:location IS NULL OR LOWER(tp.location) LIKE LOWER(CONCAT('%', :location, '%'))) AND " +
           "(:highway IS NULL OR tp.highway = :highway) AND " +
           "(:adminId IS NULL OR tp.administrator.adminId = :adminId) AND " +
           "tp.isActive = true")
    Page<TollPlaza> findByMultipleCriteria(@Param("name") String name,
                                          @Param("location") String location, 
                                          @Param("highway") String highway,
                                          @Param("adminId") Long adminId,
                                          Pageable pageable);
}