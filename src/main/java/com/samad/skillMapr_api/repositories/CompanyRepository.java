package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.Company;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {
    boolean existsByName(String name);
    Optional<Company> findByName(String name);

    Optional<Company> findByEmail(String email);
    boolean existsByEmail(String email);
    
    Optional<Company> findByLoginEmail(String loginEmail);
    boolean existsByLoginEmail(String loginEmail);
    
    // Search functionality
    @Query("SELECT c FROM Company c WHERE " +
           "LOWER(c.name) LIKE LOWER(CONCAT('%', :name, '%')) OR " +
           "LOWER(c.email) LIKE LOWER(CONCAT('%', :email, '%')) OR " +
           "LOWER(c.loginEmail) LIKE LOWER(CONCAT('%', :loginEmail, '%'))")
    Page<Company> findByNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrLoginEmailContainingIgnoreCase(
        @Param("name") String name, 
        @Param("email") String email, 
        @Param("loginEmail") String loginEmail, 
        Pageable pageable
    );
    
    // Find by status
    Page<Company> findByStatus(Company.CompanyStatus status, Pageable pageable);
    
    // Find active companies
    Page<Company> findByIsActiveTrue(Pageable pageable);
}