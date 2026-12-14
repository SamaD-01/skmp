package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.ProjectAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectAssignmentRepository extends JpaRepository<ProjectAssignment, Long> {

    @EntityGraph(attributePaths = {"user", "assignedBy"})
    List<ProjectAssignment> findByProjectIdOrderByAssignedAtAsc(Long projectId);

    @EntityGraph(attributePaths = {"project", "project.requiredSkills"})
    List<ProjectAssignment> findByUserIdOrderByAssignedAtDesc(Long userId);

    Optional<ProjectAssignment> findByProjectIdAndUserId(Long projectId, Long userId);

    boolean existsByProjectIdAndUserId(Long projectId, Long userId);

    long countByProjectId(Long projectId);

    long countByUserId(Long userId);
}
