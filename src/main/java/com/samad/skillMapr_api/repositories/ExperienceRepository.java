package com.samad.skillMapr_api.repositories;

import com.samad.skillMapr_api.models.Experience;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {
    List<Experience> findByUserId(Long userId);
    List<Experience> findBySkillId(Long skillId);
}
