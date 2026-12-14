package com.samad.skillMapr_api.data;

import com.samad.skillMapr_api.models.*;
import com.samad.skillMapr_api.repositories.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Experience;
import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.repositories.ExperienceRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.services.UserService;

import lombok.RequiredArgsConstructor;

/**
 * Demo data for local development only (profile "dev"), on an empty database, when
 * APP_SEED_PASSWORD is set. All seeded accounts share that password. Each former company
 * login (admin@<company>) is now an individual COMPANY_ADMIN user of that company.
 */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final ExperienceRepository experienceRepository;
    private final UserService userService;
    private final ProjectRepository projectRepository;
    private final LearningPathRepository learningPathRepository;
    private final LearningAssignmentRepository learningAssignmentRepository;

    @Value("${app.seed.password:}")
    private String seedPassword;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        if (seedPassword == null || seedPassword.length() < 8) {
            log.warn("Dev seeding skipped: set APP_SEED_PASSWORD (min 8 chars) to seed demo data");
            return;
        }
        List<Skill> skills = skillRepository.saveAll(List.of(
            skill("Java", "A high-level, class-based, object-oriented programming language.", "Programming Language"),
            skill("Spring Boot", "A framework for building production-ready Spring applications.", "Framework"),
            skill("Angular", "A platform for building mobile and desktop web applications.", "Frontend Framework"),
            skill("PostgreSQL", "A powerful, open source object-relational database system.", "Database")));

        userRepository.save(account("Admin User", "admin@skillmapr.com", Role.SUPER_ADMIN, null));

        Company techCorp = null;
        for (String[] c : new String[][] {
                {"TechCorp Solutions", "contact@techcorp.com", "admin@techcorp.com", "John Smith"},
                {"DataFlow Analytics", "info@dataflow.io", "admin@dataflow.io", "Sarah Johnson"},
                {"CloudFirst Technologies", "hello@cloudfirst.net", "admin@cloudfirst.net", "Michael Chen"},
                {"AI Innovations Lab", "contact@ailab.org", "admin@ailab.org", "Dr. Emily Rodriguez"},
                {"SecureNet Systems", "security@securenet.com", "admin@securenet.com", "David Wilson"}}) {
            Company company = companyRepository.save(Company.builder()
                    .name(c[0]).email(c[1]).contactPerson(c[3]).build());
            userRepository.save(account(c[3], c[2], Role.COMPANY_ADMIN, company));
            if (techCorp == null) techCorp = company;
        }

        User collaborator = userRepository.save(account("Normal User", "user@skillmapr.com", Role.USER, techCorp));
        experienceRepository.saveAll(List.of(
            Experience.builder().description("Java backend developer").yearsOfExperience(2)
                    .level(Experience.Level.ADVANCED).user(collaborator).skill(skills.get(0)).build(),
            Experience.builder().description("Spring Boot developer").yearsOfExperience(3)
                    .level(Experience.Level.INTERMEDIATE).user(collaborator).skill(skills.get(1)).build()));
        userRepository.save(account("Second Collaborator", "user2@skillmapr.com", Role.USER, techCorp));

        projectRepository.saveAll(List.of(
            Project.builder().name("Customer Portal").description("New self-service portal for customers.")
                    .company(techCorp).status(Project.Status.OPEN).startDate(LocalDate.now().plusWeeks(2))
                    .requiredSkills(new ArrayList<>(List.of(skills.get(0), skills.get(2)))).build(),
            Project.builder().name("Data Warehouse Migration").description("Move reporting to PostgreSQL.")
                    .company(techCorp).status(Project.Status.IN_PROGRESS)
                    .requiredSkills(new ArrayList<>(List.of(skills.get(3)))).build()));

        LearningPath path = LearningPath.builder().company(techCorp).title("Spring Boot fundamentals")
                .description("From first endpoint to tested service.").targetSkill(skills.get(1)).build();
        path.getSteps().add(LearningStep.builder().path(path).position(0).title("Spring Boot reference: getting started")
                .url("https://docs.spring.io/spring-boot/index.html").build());
        path.getSteps().add(LearningStep.builder().path(path).position(1).title("Build a REST endpoint").build());
        path.getSteps().add(LearningStep.builder().path(path).position(2).title("Write an integration test").build());
        learningPathRepository.save(path);
        learningAssignmentRepository.save(LearningAssignment.builder().path(path).user(collaborator)
                .dueDate(LocalDate.now().plusWeeks(3)).build());
        log.info("Dev demo data seeded");
    }

    private User account(String name, String email, Role role, Company company) {
        return userService.newAccount(name, email, seedPassword, role, company);
    }

    private static Skill skill(String name, String description, String category) {
        return Skill.builder().name(name).description(description).category(category).build();
    }
}
