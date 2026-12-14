package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.ProjectRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRequestRepository extends JpaRepository<ProjectRequest, Long> {

    @EntityGraph(attributePaths = {"project", "project.company", "user", "decidedBy"})
    Optional<ProjectRequest> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"project", "user", "decidedBy"})
    List<ProjectRequest> findByProjectCompanyIdAndStatusOrderByCreatedAtAsc(Long companyId, ProjectRequest.Status status);

    @EntityGraph(attributePaths = {"project", "user", "decidedBy"})
    List<ProjectRequest> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    @EntityGraph(attributePaths = {"project", "user", "decidedBy"})
    List<ProjectRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByProjectIdAndUserIdAndStatus(Long projectId, Long userId, ProjectRequest.Status status);

    long countByProjectCompanyIdAndStatus(Long companyId, ProjectRequest.Status status);

    long countByUserIdAndStatus(Long userId, ProjectRequest.Status status);
}
