package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.VehicleType;
import com.example.toll_plaza_system.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    
    // Find vehicle by license plate
    Optional<Vehicle> findByLicensePlate(String licensePlate);
    
    // Alias method for registration number (compatibility with display templates)
    default Optional<Vehicle> findByRegistrationNumber(String registrationNumber) {
        return findByLicensePlate(registrationNumber);
    }
    
    // Find vehicles by vehicle type (updated to use VehicleType enum)
    List<Vehicle> findByVehicleType(VehicleType vehicleType);
    
    // Find vehicles by user
    List<Vehicle> findByUser(User user);
    
    // Find vehicles by user ID
    @Query("SELECT v FROM Vehicle v WHERE v.user.id = :userId")
    List<Vehicle> findByUserId(@Param("userId") Long userId);
    
    // Find user's first vehicle for auto-assignment
    Optional<Vehicle> findTopByUserOrderByIdAsc(User user);
    
    // Check if license plate exists
    boolean existsByLicensePlate(String licensePlate);
    
    // Schema B: convenience by vehicle_no
    Optional<Vehicle> findByVehicleNo(String vehicleNo);
    
    // Custom query to find vehicles by user and type (updated to use VehicleType enum)
    @Query("SELECT v FROM Vehicle v WHERE v.user.id = :userId AND v.vehicleType = :type")
    List<Vehicle> findByUserIdAndVehicleType(@Param("userId") Long userId, @Param("type") VehicleType type);
    
    // Custom query to count vehicles by type (updated to use VehicleType enum)
    @Query("SELECT COUNT(v) FROM Vehicle v WHERE v.vehicleType = :type")
    long countByVehicleType(@Param("type") VehicleType type);
    
    // Count vehicles by user
    @Query("SELECT COUNT(v) FROM Vehicle v WHERE v.user.id = :userId")
    long countByUserId(@Param("userId") Long userId);
    
    // Find vehicles by license plate pattern (partial match)
    @Query("SELECT v FROM Vehicle v WHERE v.licensePlate LIKE %:pattern%")
    List<Vehicle> findByLicensePlateContaining(@Param("pattern") String pattern);
    
    
    // Find vehicles by multiple vehicle types
    @Query("SELECT v FROM Vehicle v WHERE v.vehicleType IN :vehicleTypes")
    List<Vehicle> findByVehicleTypeIn(@Param("vehicleTypes") List<VehicleType> vehicleTypes);
    
    
    // Check if user has vehicle of specific type
    @Query("SELECT COUNT(v) > 0 FROM Vehicle v WHERE v.user.id = :userId AND v.vehicleType = :vehicleType")
    boolean existsByUserIdAndVehicleType(@Param("userId") Long userId, @Param("vehicleType") VehicleType vehicleType);
    
    // ===== NEW METHODS FOR VEHICLE DISPLAY FUNCTIONALITY =====
    
    // Find all vehicles ordered by creation date (newest first) - for display
    @Query("SELECT v FROM Vehicle v ORDER BY v.createdAt DESC")
    List<Vehicle> findAllOrderByCreatedAtDesc();
    
    // Search vehicles by vehicle type (case-insensitive) - for search functionality
    @Query("SELECT v FROM Vehicle v WHERE LOWER(CAST(v.vehicleType AS string)) LIKE LOWER(CONCAT('%', :vehicleType, '%'))")
    List<Vehicle> findByVehicleTypeContainingIgnoreCase(@Param("vehicleType") String vehicleType);
    
    // Search vehicles by owner name (case-insensitive) - for search functionality
    @Query("SELECT v FROM Vehicle v WHERE LOWER(v.user.fullName) LIKE LOWER(CONCAT('%', :ownerName, '%')) OR LOWER(v.user.username) LIKE LOWER(CONCAT('%', :ownerName, '%'))")
    List<Vehicle> findByOwnerNameContainingIgnoreCase(@Param("ownerName") String ownerName);
    
    // Find vehicles by year range - for filtering
    @Query("SELECT v FROM Vehicle v WHERE v.year BETWEEN :startYear AND :endYear")
    List<Vehicle> findByYearBetween(@Param("startYear") Integer startYear, @Param("endYear") Integer endYear);
    
    // Search vehicles by make (case-insensitive)
    @Query("SELECT v FROM Vehicle v WHERE LOWER(v.make) LIKE LOWER(CONCAT('%', :make, '%'))")
    List<Vehicle> findByMakeContainingIgnoreCase(@Param("make") String make);
    
    // Search vehicles by model (case-insensitive)
    @Query("SELECT v FROM Vehicle v WHERE LOWER(v.model) LIKE LOWER(CONCAT('%', :model, '%'))")
    List<Vehicle> findByModelContainingIgnoreCase(@Param("model") String model);
    
    // Search vehicles by color (case-insensitive)
    @Query("SELECT v FROM Vehicle v WHERE LOWER(v.color) LIKE LOWER(CONCAT('%', :color, '%'))")
    List<Vehicle> findByColorContainingIgnoreCase(@Param("color") String color);
    
    // Combined search method for multiple criteria
    @Query("SELECT v FROM Vehicle v WHERE " +
           "(:licensePlate IS NULL OR LOWER(v.licensePlate) LIKE LOWER(CONCAT('%', :licensePlate, '%'))) AND " +
           "(:vehicleType IS NULL OR v.vehicleType = :vehicleType) AND " +
           "(:make IS NULL OR LOWER(v.make) LIKE LOWER(CONCAT('%', :make, '%'))) AND " +
           "(:model IS NULL OR LOWER(v.model) LIKE LOWER(CONCAT('%', :model, '%'))) AND " +
           "(:year IS NULL OR v.year = :year) AND " +
           "(:userId IS NULL OR v.user.id = :userId)")
    List<Vehicle> findVehiclesByCriteria(@Param("licensePlate") String licensePlate,
                                       @Param("vehicleType") VehicleType vehicleType,
                                       @Param("make") String make,
                                       @Param("model") String model,
                                       @Param("year") Integer year,
                                       @Param("userId") Long userId);
    
    // Get vehicle statistics for dashboard
    @Query("SELECT COUNT(v) FROM Vehicle v")
    long getTotalVehicleCount();
    
    @Query("SELECT COUNT(DISTINCT v.user.id) FROM Vehicle v")
    long getDistinctOwnerCount();
    
    // Get vehicles by year for statistics
    @Query("SELECT v.year, COUNT(v) FROM Vehicle v WHERE v.year IS NOT NULL GROUP BY v.year ORDER BY v.year DESC")
    List<Object[]> getVehicleCountByYear();
    
    // Get vehicles by type for statistics
    @Query("SELECT v.vehicleType, COUNT(v) FROM Vehicle v GROUP BY v.vehicleType ORDER BY COUNT(v) DESC")
    List<Object[]> getVehicleCountByType();
    
    // Get vehicles by make for statistics
    @Query("SELECT v.make, COUNT(v) FROM Vehicle v WHERE v.make IS NOT NULL GROUP BY v.make ORDER BY COUNT(v) DESC")
    List<Object[]> getVehicleCountByMake();
    
    // Recently added vehicles (last 30 days)
    @Query("SELECT v FROM Vehicle v WHERE v.createdAt >= :thirtyDaysAgo ORDER BY v.createdAt DESC")
    List<Vehicle> findRecentlyAddedVehicles(@Param("thirtyDaysAgo") java.time.LocalDateTime thirtyDaysAgo);
    
    // Find vehicles with missing details (for data quality)
    @Query("SELECT v FROM Vehicle v WHERE v.make IS NULL OR v.model IS NULL OR v.year IS NULL")
    List<Vehicle> findVehiclesWithMissingDetails();
    
    // Pagination support for large datasets
    @Query(value = "SELECT v FROM Vehicle v ORDER BY v.createdAt DESC",
           countQuery = "SELECT COUNT(v) FROM Vehicle v")
    org.springframework.data.domain.Page<Vehicle> findAllVehiclesPaginated(org.springframework.data.domain.Pageable pageable);
    
    // Search with pagination
    @Query(value = "SELECT v FROM Vehicle v WHERE " +
           "(:searchTerm IS NULL OR " +
           "LOWER(v.licensePlate) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(v.make) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(v.model) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(CAST(v.vehicleType AS string)) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(v.user.fullName) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) " +
           "ORDER BY v.createdAt DESC",
           countQuery = "SELECT COUNT(v) FROM Vehicle v WHERE " +
           "(:searchTerm IS NULL OR " +
           "LOWER(v.licensePlate) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(v.make) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(v.model) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(CAST(v.vehicleType AS string)) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(v.user.fullName) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    org.springframework.data.domain.Page<Vehicle> searchVehiclesPaginated(@Param("searchTerm") String searchTerm, 
                                                                         org.springframework.data.domain.Pageable pageable);
}