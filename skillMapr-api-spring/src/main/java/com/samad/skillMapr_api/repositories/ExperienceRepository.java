package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.Experience;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {

    @EntityGraph(attributePaths = {"user", "skill", "reviewedBy"})
    List<Experience> findByUserIdOrderBySkillNameAsc(Long userId);

    @EntityGraph(attributePaths = {"user", "skill", "reviewedBy"})
    List<Experience> findByUserCompanyIdOrderByCreatedAtDesc(Long companyId);

    @EntityGraph(attributePaths = {"user", "skill", "reviewedBy"})
    List<Experience> findByUserCompanyIdAndStatusOrderByCreatedAtAsc(Long companyId, Experience.Status status);

    @EntityGraph(attributePaths = {"user", "skill", "reviewedBy"})
    List<Experience> findBySkillIdAndUserCompanyId(Long skillId, Long companyId);

    @EntityGraph(attributePaths = {"user", "user.company", "skill", "reviewedBy"})
    Optional<Experience> findWithUserById(Long id);

    boolean existsBySkillId(Long skillId);

    boolean existsByUserIdAndSkillId(Long userId, Long skillId);

    long countByUserCompanyIdAndStatus(Long companyId, Experience.Status status);

    long countByUserIdAndStatus(Long userId, Experience.Status status);

    /** Approved skills of a company: [skillName, count], most common first. */
    @Query("SELECT e.skill.name, COUNT(e) FROM Experience e WHERE e.user.company.id = :companyId " +
           "AND e.status = com.samad.skillMapr_api.models.Experience.Status.APPROVED " +
           "GROUP BY e.skill.name ORDER BY COUNT(e) DESC, e.skill.name ASC")
    List<Object[]> topApprovedSkills(@Param("companyId") Long companyId);
}
