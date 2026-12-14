/** Types mirroring the backend DTOs. */

export type Role = 'SUPER_ADMIN' | 'COMPANY_ADMIN' | 'USER';

export interface AppUser {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  active: boolean;
  companyId: number | null;
  companyName: string | null;
  createdAt: string;
}

export interface Skill {
  id: number;
  name: string;
  description?: string;
  category?: string;
}

export type Level = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
export type DeclarationStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface SkillDeclaration {
  id: number;
  description: string | null;
  yearsOfExperience: number;
  level: Level;
  userId: number;
  userFullName: string;
  skillId: number;
  skillName: string;
  skillCategory: string | null;
  status: DeclarationStatus;
  rejectionReason: string | null;
  reviewedByName: string | null;
  reviewedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface SkillDeclarationRequest {
  skillId: number;
  description?: string | null;
  yearsOfExperience: number;
  level: Level;
}

export type ProjectStatus = 'OPEN' | 'IN_PROGRESS' | 'CLOSED';

export interface Project {
  id: number;
  name: string;
  description: string | null;
  companyId: number;
  companyName: string;
  requiredSkills: Skill[] | null;
  status: ProjectStatus;
  startDate: string | null;
  endDate: string | null;
  createdAt: string;
}

export interface ProjectRequestBody {
  name: string;
  description?: string | null;
  requiredSkillIds: number[];
  status: ProjectStatus;
  startDate?: string | null;
  endDate?: string | null;
}

export type JoinRequestStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'WITHDRAWN';

export interface JoinRequest {
  id: number;
  projectId: number;
  projectName: string;
  userId: number;
  userFullName: string;
  userEmail: string;
  status: JoinRequestStatus;
  message: string | null;
  decisionReason: string | null;
  decidedByName: string | null;
  decidedAt: string | null;
  createdAt: string;
}

export interface ProjectAssignment {
  id: number;
  projectId: number;
  userId: number;
  userFullName: string;
  userEmail: string;
  assignedByName: string | null;
  assignedAt: string;
}

export interface CollaboratorProject {
  project: Project;
  assigned: boolean;
  assignedAt: string | null;
  myRequestStatus: JoinRequestStatus | null;
  myPendingRequestId: number | null;
}

export interface LearningStep {
  id: number;
  position: number;
  title: string;
  url: string | null;
}

export interface LearningPath {
  id: number;
  title: string;
  description: string | null;
  targetSkillId: number | null;
  targetSkillName: string | null;
  steps: LearningStep[];
  assignedCount: number;
  completedCount: number;
  createdAt: string;
}

export interface LearningPathRequest {
  title: string;
  description?: string | null;
  targetSkillId?: number | null;
  steps: { id?: number | null; title: string; url?: string | null }[];
}

export interface LearningAssignment {
  id: number;
  pathId: number;
  pathTitle: string;
  userId: number;
  userFullName: string;
  userEmail: string;
  dueDate: string | null;
  assignedAt: string;
  completedAt: string | null;
  completedSteps: number;
  totalSteps: number;
  progressPercent: number;
  overdue: boolean;
}

export interface MyLearning {
  assignmentId: number;
  pathId: number;
  title: string;
  description: string | null;
  targetSkillName: string | null;
  dueDate: string | null;
  assignedAt: string;
  completedAt: string | null;
  steps: (LearningStep & { done: boolean; completedAt: string | null })[];
  completedSteps: number;
  totalSteps: number;
  progressPercent: number;
  overdue: boolean;
}

export interface PlatformDashboard {
  activeCompanies: number;
  suspendedCompanies: number;
  archivedCompanies: number;
  companiesCreatedLast30Days: number;
  companyAdmins: number;
  collaborators: number;
  catalogueSkills: number;
}

export interface CompanyDashboard {
  collaborators: number;
  activeCollaborators: number;
  companyAdmins: number;
  pendingSkillReviews: number;
  approvedSkills: number;
  pendingProjectRequests: number;
  openProjects: number;
  inProgressProjects: number;
  closedProjects: number;
  learningPaths: number;
  learningInProgress: number;
  learningCompleted: number;
  learningOverdue: number;
  topApprovedSkills: { name: string; count: number }[];
}

export interface MyDashboard {
  pendingSkills: number;
  approvedSkills: number;
  rejectedSkills: number;
  assignedProjects: number;
  pendingProjectRequests: number;
  learningAssigned: number;
  learningCompleted: number;
  learningOverdue: number;
  upcomingLearning: MyLearning[];
}
