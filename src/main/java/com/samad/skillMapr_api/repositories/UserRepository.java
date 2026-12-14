package com.samad.skillMapr_api.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.models.Company;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    
    // Company-scoped user queries
    List<User> findByCompany(Company company);
    List<User> findByCompanyId(Long companyId);
    Page<User> findByCompany(Company company, Pageable pageable);
    Page<User> findByCompanyId(Long companyId, Pageable pageable);
    
    // Search users by company
    @Query("SELECT u FROM User u WHERE u.company.id = :companyId AND " +
           "(LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))")
    List<User> findByCompanyIdAndSearch(@Param("companyId") Long companyId, @Param("search") String search);
    
    // Check if user belongs to company
    boolean existsByIdAndCompanyId(Long userId, Long companyId);
}
