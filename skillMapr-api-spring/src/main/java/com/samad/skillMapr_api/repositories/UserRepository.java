package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.Role;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.samad.skillMapr_api.models.User;

public interface UserRepository extends JpaRepository<User, Long> {

    /** Emails are stored lower-cased; callers must normalize. */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "company")
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findWithCompanyById(@Param("id") Long id);

    @EntityGraph(attributePaths = "company")
    @Query("SELECT u FROM User u WHERE u.email = :email")
    Optional<User> findWithCompanyByEmail(@Param("email") String email);

    // ---- Tenant-scoped queries: always filter by the caller's company id ----

    @EntityGraph(attributePaths = "company")
    Optional<User> findByIdAndCompanyId(Long id, Long companyId);

    @EntityGraph(attributePaths = "company")
    Page<User> findByCompanyId(Long companyId, Pageable pageable);

    @EntityGraph(attributePaths = "company")
    @Query("SELECT u FROM User u WHERE u.company.id = :companyId AND " +
           "(LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))")
    List<User> findByCompanyIdAndSearch(@Param("companyId") Long companyId, @Param("search") String search);

    @EntityGraph(attributePaths = "company")
    @Query("SELECT u FROM User u")
    Page<User> findAllWithCompany(Pageable pageable);

    long countByCompanyIdAndRole(Long companyId, Role role);

    long countByCompanyIdAndRoleAndActive(Long companyId, Role role, boolean active);

    long countByRole(Role role);

    @EntityGraph(attributePaths = "company")
    List<User> findByCompanyIdAndRoleOrderByFullNameAsc(Long companyId, Role role);
}
