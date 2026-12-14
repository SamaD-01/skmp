package com.samad.skillMapr_api.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.samad.skillMapr_api.models.Company;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    @Query("SELECT c FROM Company c WHERE " +
           "LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%'))")
    Page<Company> search(@Param("q") String query, Pageable pageable);

    @Query("SELECT c FROM Company c WHERE c.status <> com.samad.skillMapr_api.models.Company.CompanyStatus.ARCHIVED AND (" +
           "LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<Company> searchNotArchived(@Param("q") String query, Pageable pageable);

    Page<Company> findByStatus(Company.CompanyStatus status, Pageable pageable);

    Page<Company> findByStatusNot(Company.CompanyStatus status, Pageable pageable);

    long countByStatus(Company.CompanyStatus status);

    long countByCreatedAtAfter(java.time.LocalDateTime since);
}
