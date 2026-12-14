package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.LearningAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearningAssignmentRepository extends JpaRepository<LearningAssignment, Long> {

    @EntityGraph(attributePaths = {"user", "completedSteps"})
    List<LearningAssignment> findByPathIdOrderByAssignedAtAsc(Long pathId);

    @EntityGraph(attributePaths = {"path", "path.steps", "path.targetSkill"})
    List<LearningAssignment> findByUserIdOrderByAssignedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"path", "path.steps", "path.targetSkill"})
    Optional<LearningAssignment> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"user", "path"})
    List<LearningAssignment> findByPathCompanyId(Long companyId);

    Optional<LearningAssignment> findByPathIdAndUserId(Long pathId, Long userId);

    boolean existsByPathIdAndUserId(Long pathId, Long userId);
}
