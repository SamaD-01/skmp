package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.LearningPath;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Every finder is company-scoped. */
public interface LearningPathRepository extends JpaRepository<LearningPath, Long> {

    @EntityGraph(attributePaths = {"steps", "targetSkill"})
    List<LearningPath> findByCompanyIdOrderByTitleAsc(Long companyId);

    @EntityGraph(attributePaths = {"steps", "targetSkill"})
    Optional<LearningPath> findByIdAndCompanyId(Long id, Long companyId);

    long countByCompanyId(Long companyId);
}
