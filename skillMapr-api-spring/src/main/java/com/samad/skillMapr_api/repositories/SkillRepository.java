package com.samad.skillMapr_api.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.samad.skillMapr_api.models.Skill;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    List<Skill> findByCategoryIgnoreCase(String category);
    Optional<Skill> findByName(String name);
    boolean existsByNameIgnoreCase(String name);

    @Query("SELECT COUNT(us) > 0 FROM UserSkill us WHERE us.skill.id = :skillId")
    boolean isUsedByUserSkill(@Param("skillId") Long skillId);
}
