package com.samad.skillMapr_api.data;

import com.samad.skillMapr_api.models.Experience;
import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.ExperienceRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;
import com.samad.skillMapr_api.repositories.UserRepository;

import lombok.Builder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Builder
public class ExperienceSeeder {

    private final ExperienceRepository experienceRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;

    public void seed() {
        if (experienceRepository.count() == 0) {
            User user = userRepository.findByEmail("user@skillmapr.com").orElse(null);
            Skill skill1 = skillRepository.findByName("Java").orElse(null);
            Skill skill2 = skillRepository.findByName("Spring Boot").orElse(null);

            if (user != null && skill1 != null && skill2 != null) {
                List<Experience> experiences = List.of(
                    Experience.builder()
                        .description("Java backend developer")
                        .yearsOfExperience(2)
                        .level(Experience.Level.ADVANCED)
                        .user(user)
                        .skill(skill1)
                        .build(),
                    Experience.builder()
                        .description("Spring Boot developer")
                        .yearsOfExperience(3)
                        .level(Experience.Level.INTERMEDIATE)
                        .user(user)
                        .skill(skill2)
                        .build()
                );
                experienceRepository.saveAll(experiences);
                System.out.println("✅ Experiences seeded");
            }
        }
    }
}
