package com.samad.skillMapr_api.data;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserSeeder userSeeder;
    private final SkillSeeder skillSeeder;
    private final ExperienceSeeder experienceSeeder;
    private final CompanySeeder companySeeder;

    @Override
    public void run(String... args) {
        userSeeder.seed();
        skillSeeder.seed();
        experienceSeeder.seed();
        companySeeder.seed();

        System.out.println("✅ Data seeding completed");
    }
}
