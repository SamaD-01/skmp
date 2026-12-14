package com.samad.skillMapr_api.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.samad.skillMapr_api.models.Experience;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {

    @EntityGraph(attributePaths = {"user", "skill"})
    List<Experience> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "skill"})
    List<Experience> findByUserCompanyId(Long companyId);

    @EntityGraph(attributePaths = {"user", "skill"})
    List<Experience> findBySkillIdAndUserCompanyId(Long skillId, Long companyId);

    @EntityGraph(attributePaths = {"user", "user.company", "skill"})
    Optional<Experience> findWithUserById(Long id);

    boolean existsBySkillId(Long skillId);
}
