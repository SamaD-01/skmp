package com.samad.skillMapr_api.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.samad.skillMapr_api.models.Project;

/** Every finder is scoped by company id; there is deliberately no unscoped lookup used by the API. */
public interface ProjectRepository extends JpaRepository<Project, Long> {

    @EntityGraph(attributePaths = {"company", "requiredSkills"})
    Page<Project> findByCompanyId(Long companyId, Pageable pageable);

    @EntityGraph(attributePaths = {"company", "requiredSkills"})
    Optional<Project> findByIdAndCompanyId(Long id, Long companyId);

    @EntityGraph(attributePaths = {"company", "requiredSkills"})
    Page<Project> findByCompanyIdAndNameContainingIgnoreCase(Long companyId, String name, Pageable pageable);

    long countByCompanyId(Long companyId);

    boolean existsByRequiredSkillsId(Long skillId);

    @EntityGraph(attributePaths = {"company", "requiredSkills"})
    List<Project> findByCompanyIdAndStatusOrderByNameAsc(Long companyId, Project.Status status);

    long countByCompanyIdAndStatus(Long companyId, Project.Status status);
}
