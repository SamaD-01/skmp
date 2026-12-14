package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.Skill;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    List<Skill> findByCategory(String category);
    Optional<Skill> findByName(String name);
}