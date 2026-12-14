package com.samad.skillMapr_api.data;

import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.repositories.SkillRepository;

import lombok.Builder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Builder
public class SkillSeeder {

    private final SkillRepository skillRepository;

    public void seed() {
        if (skillRepository.count() == 0) {
            List<Skill> skills = List.of(
                Skill.builder()
                    .name("Java")
                    .description("A high-level, class-based, object-oriented programming language.")
                    .category("Programming Language")
                    .build(),
                Skill.builder()
                    .name("Spring Boot")
                    .description("A framework for building production-ready Spring applications.")
                    .category("Framework")
                    .build(),
                Skill.builder()
                    .name("Angular")
                    .description("A platform for building mobile and desktop web applications.")
                    .category("Frontend Framework")
                    .build(),
                Skill.builder()
                    .name("PostgreSQL")
                    .description("A powerful, open source object-relational database system.")
                    .category("Database")
                    .build()
            );
            skillRepository.saveAll(skills);
            System.out.println("✅ Skills seeded");
        }
    }
}
