package com.samad.skillMapr_api.services;

import com.samad.skillMapr_api.dto.DashboardResponses;
import com.samad.skillMapr_api.dto.DashboardResponses.NamedCount;
import com.samad.skillMapr_api.dto.Learning.MyLearningResponse;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Experience;
import com.samad.skillMapr_api.models.LearningAssignment;
import com.samad.skillMapr_api.models.Project;
import com.samad.skillMapr_api.models.ProjectRequest;
import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.repositories.*;
import com.samad.skillMapr_api.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Role-specific dashboards, each strictly scoped to what the caller may see. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final ExperienceRepository experienceRepository;
    private final ProjectRepository projectRepository;
    private final ProjectRequestRepository requestRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final LearningPathRepository pathRepository;
    private final LearningAssignmentRepository learningAssignmentRepository;
    private final LearningService learningService;
    private final CurrentUser currentUser;

    /** Super Administrator: platform-level counts only (no tenant business data). */
    public DashboardResponses.Platform platform() {
        return new DashboardResponses.Platform(
                companyRepository.countByStatus(Company.CompanyStatus.ACTIVE),
                companyRepository.countByStatus(Company.CompanyStatus.INACTIVE),
                companyRepository.countByStatus(Company.CompanyStatus.ARCHIVED),
                companyRepository.countByCreatedAtAfter(LocalDateTime.now().minusDays(30)),
                userRepository.countByRole(Role.COMPANY_ADMIN),
                userRepository.countByRole(Role.USER),
                skillRepository.count());
    }

    /** Company Administrator: their company only. */
    public DashboardResponses.Company company() {
        Long companyId = currentUser.requireCompanyId();
        List<LearningAssignment> learning = learningAssignmentRepository.findByPathCompanyId(companyId);
        LocalDate today = LocalDate.now();
        long completed = learning.stream().filter(a -> a.getCompletedAt() != null).count();
        long overdue = learning.stream().filter(a -> a.getCompletedAt() == null && a.getDueDate() != null
                && a.getDueDate().isBefore(today)).count();
        List<NamedCount> top = experienceRepository.topApprovedSkills(companyId).stream()
                .limit(5).map(r -> new NamedCount((String) r[0], (Long) r[1])).toList();
        return new DashboardResponses.Company(
                userRepository.countByCompanyIdAndRole(companyId, Role.USER),
                userRepository.countByCompanyIdAndRoleAndActive(companyId, Role.USER, true),
                userRepository.countByCompanyIdAndRole(companyId, Role.COMPANY_ADMIN),
                experienceRepository.countByUserCompanyIdAndStatus(companyId, Experience.Status.PENDING),
                experienceRepository.countByUserCompanyIdAndStatus(companyId, Experience.Status.APPROVED),
                requestRepository.countByProjectCompanyIdAndStatus(companyId, ProjectRequest.Status.PENDING),
                projectRepository.countByCompanyIdAndStatus(companyId, Project.Status.OPEN),
                projectRepository.countByCompanyIdAndStatus(companyId, Project.Status.IN_PROGRESS),
                projectRepository.countByCompanyIdAndStatus(companyId, Project.Status.CLOSED),
                pathRepository.countByCompanyId(companyId),
                learning.size() - completed, completed, overdue, top);
    }

    /** Collaborator: only the caller's own data. */
    public DashboardResponses.Me me() {
        currentUser.requireCompanyId();
        Long me = currentUser.get().id();
        List<MyLearningResponse> learning = learningService.mine();
        List<MyLearningResponse> upcoming = learning.stream()
                .filter(l -> l.completedAt() == null)
                .sorted(Comparator.comparing(MyLearningResponse::dueDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(3).toList();
        return new DashboardResponses.Me(
                experienceRepository.countByUserIdAndStatus(me, Experience.Status.PENDING),
                experienceRepository.countByUserIdAndStatus(me, Experience.Status.APPROVED),
                experienceRepository.countByUserIdAndStatus(me, Experience.Status.REJECTED),
                assignmentRepository.countByUserId(me),
                requestRepository.countByUserIdAndStatus(me, ProjectRequest.Status.PENDING),
                learning.size(),
                learning.stream().filter(l -> l.completedAt() != null).count(),
                learning.stream().filter(MyLearningResponse::overdue).count(),
                upcoming);
    }
}
