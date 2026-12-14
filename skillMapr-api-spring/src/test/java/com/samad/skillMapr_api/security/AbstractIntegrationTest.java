package com.samad.skillMapr_api.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.samad.skillMapr_api.config.JwtUtils;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Experience;
import com.samad.skillMapr_api.models.Project;
import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.*;

/**
 * Two-tenant fixture used by all security tests:
 *   superAdmin (no company)
 *   tenant A: adminA, userA1, userA2, projectA, experience expA1 (owner userA1)
 *   tenant B: adminB, userB1, projectB, experience expB1 (owner userB1)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    protected static final String PASSWORD = "Correct-Horse-9";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected JwtUtils jwt;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected UserRepository users;
    @Autowired protected CompanyRepository companies;
    @Autowired protected ProjectRepository projects;
    @Autowired protected SkillRepository skills;
    @Autowired protected ExperienceRepository experiences;

    protected User superAdmin, adminA, userA1, userA2, adminB, userB1;
    protected Company tenantA, tenantB;
    protected Project projectA, projectB;
    protected Skill javaSkill, sqlSkill;
    protected Experience expA1, expB1;

    @BeforeEach
    void resetAndSeed() {
        jdbc.execute("TRUNCATE learning_step_completions, learning_assignments, learning_steps, learning_paths, project_assignments, project_requests, cr_profiles, project_required_skills, projects, experiences, users, skills, companies RESTART IDENTITY CASCADE");
        javaSkill = skills.save(Skill.builder().name("Java").category("Language").build());
        sqlSkill = skills.save(Skill.builder().name("SQL").category("Language").build());
        superAdmin = user("Super Admin", "root@platform.test", Role.SUPER_ADMIN, null);
        tenantA = companies.save(Company.builder().name("Tenant A").email("contact@a.test").build());
        tenantB = companies.save(Company.builder().name("Tenant B").email("contact@b.test").build());
        adminA = user("Admin A", "admin@a.test", Role.COMPANY_ADMIN, tenantA);
        userA1 = user("User A1", "a1@a.test", Role.USER, tenantA);
        userA2 = user("User A2", "a2@a.test", Role.USER, tenantA);
        adminB = user("Admin B", "admin@b.test", Role.COMPANY_ADMIN, tenantB);
        userB1 = user("User B1", "b1@b.test", Role.USER, tenantB);
        projectA = projects.save(Project.builder().name("Project A").company(tenantA).requiredSkills(new java.util.ArrayList<>()).build());
        projectB = projects.save(Project.builder().name("Project B").company(tenantB).requiredSkills(new java.util.ArrayList<>()).build());
        expA1 = experiences.save(Experience.builder().user(userA1).skill(javaSkill).yearsOfExperience(2).level(Experience.Level.ADVANCED).build());
        expB1 = experiences.save(Experience.builder().user(userB1).skill(javaSkill).yearsOfExperience(3).level(Experience.Level.EXPERT).build());
    }

    protected User user(String name, String email, Role role, Company company) {
        return users.save(User.builder().fullName(name).email(email).password(encoder.encode(PASSWORD))
                .role(role).company(company).provider("local").active(true).build());
    }

    protected String token(User u) {
        return jwt.generateToken(users.findWithCompanyById(u.getId()).orElseThrow());
    }

    protected MockHttpServletRequestBuilder as(User u, MockHttpServletRequestBuilder req) {
        return req.header("Authorization", "Bearer " + token(u));
    }

    protected MockHttpServletRequestBuilder jsonBody(MockHttpServletRequestBuilder req, Object body) throws Exception {
        return req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    protected MockHttpServletRequestBuilder getAs(User u, String url, Object... vars) { return as(u, get(url, vars)); }
    protected MockHttpServletRequestBuilder deleteAs(User u, String url, Object... vars) { return as(u, delete(url, vars)); }
    protected MockHttpServletRequestBuilder postAs(User u, Object body, String url, Object... vars) throws Exception {
        return jsonBody(as(u, post(url, vars)), body);
    }
    protected MockHttpServletRequestBuilder putAs(User u, Object body, String url, Object... vars) throws Exception {
        return jsonBody(as(u, put(url, vars)), body);
    }
    protected MockHttpServletRequestBuilder patchAs(User u, Object body, String url, Object... vars) throws Exception {
        return jsonBody(as(u, patch(url, vars)), body);
    }

    /** Reads a numeric field from a JSON response. */
    protected long idFrom(org.springframework.test.web.servlet.MvcResult result, String field) throws Exception {
        return json.readTree(result.getResponse().getContentAsString()).get(field).asLong();
    }

    protected String login(String email) throws Exception {
        var res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("email", email, "password", PASSWORD)))).andReturn();
        return res.getResponse().getStatus() + "";
    }
}
