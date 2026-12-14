import { Routes } from '@angular/router';
import { LandingPage } from './features/landingPage/pages/landing-page/landing-page';
import { Login } from './features/auth/pages/login/login';
import { Dashboard } from './features/admin/pages/dashboard/dashboard';
import { Oauth2SuccessComponent } from './features/auth/components/oauth2-success/oauth2-success';
import { AuthGuard, GuestGuard } from './core/guards/auth.guard';
import { roleHomeGuard } from './core/guards/role-home.guard';
import { AppShell } from './shared/components/layout/app-shell/app-shell';

/**
 * Authenticated areas are grouped by role inside the app shell. Route guards only improve
 * navigation; every permission is enforced again by the backend.
 */
export const routes: Routes = [
  { path: '', component: LandingPage },
  {
    path: 'auth',
    canActivate: [GuestGuard],
    children: [
      { path: 'login', component: Login },
      // No public sign-up: accounts are provisioned by administrators.
      { path: 'register', redirectTo: 'login' },
    ],
  },
  { path: 'login', redirectTo: '/auth/login', pathMatch: 'full' },
  { path: 'register', redirectTo: '/auth/login', pathMatch: 'full' },
  // Legacy entry point: route each role to its own home.
  { path: 'dashboard', canActivate: [roleHomeGuard], children: [] },

  {
    path: 'admin',
    component: AppShell,
    canActivate: [AuthGuard],
    data: { role: 'SUPER_ADMIN' },
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: Dashboard, title: 'Companies · SkillMapr' },
      { path: 'skills', title: 'Skill catalogue · SkillMapr',
        loadComponent: () => import('./features/admin/pages/skill-catalogue/skill-catalogue').then(m => m.SkillCatalogue) },
    ],
  },
  {
    path: 'corp',
    component: AppShell,
    canActivate: [AuthGuard],
    data: { role: 'COMPANY_ADMIN' },
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', title: 'Dashboard · SkillMapr',
        loadComponent: () => import('./features/corp/pages/dashboard/dashboard').then(m => m.Dashboard) },
      { path: 'users', title: 'Collaborators · SkillMapr',
        loadComponent: () => import('./features/corp/components/users-list/users-list').then(m => m.UsersList) },
      { path: 'users/new', title: 'Add collaborator · SkillMapr',
        loadComponent: () => import('./features/corp/components/user-form/user-form').then(m => m.UserForm) },
      { path: 'users/:id', title: 'Collaborator · SkillMapr',
        loadComponent: () => import('./features/corp/components/user-profile/user-profile').then(m => m.UserProfile) },
      { path: 'users/:id/edit', title: 'Edit collaborator · SkillMapr',
        loadComponent: () => import('./features/corp/components/user-form/user-form').then(m => m.UserForm) },
      { path: 'skill-reviews', title: 'Skill reviews · SkillMapr',
        loadComponent: () => import('./features/corp/pages/skill-reviews/skill-reviews').then(m => m.SkillReviews) },
      { path: 'projects', title: 'Projects · SkillMapr',
        loadComponent: () => import('./features/corp/components/project-list/project-list').then(m => m.ProjectList) },
      { path: 'projects/new', title: 'New project · SkillMapr',
        loadComponent: () => import('./features/corp/components/project-form/project-form').then(m => m.ProjectForm) },
      { path: 'projects/:id', title: 'Project · SkillMapr',
        loadComponent: () => import('./features/corp/pages/project-detail/project-detail').then(m => m.ProjectDetail) },
      { path: 'projects/:id/edit', title: 'Edit project · SkillMapr',
        loadComponent: () => import('./features/corp/components/project-form/project-form').then(m => m.ProjectForm) },
      { path: 'learning', title: 'Learning paths · SkillMapr',
        loadComponent: () => import('./features/corp/pages/learning/learning-list').then(m => m.LearningList) },
      { path: 'learning/new', title: 'New learning path · SkillMapr',
        loadComponent: () => import('./features/corp/pages/learning/learning-form').then(m => m.LearningForm) },
      { path: 'learning/:id', title: 'Learning path · SkillMapr',
        loadComponent: () => import('./features/corp/pages/learning/learning-detail').then(m => m.LearningDetail) },
      { path: 'learning/:id/edit', title: 'Edit learning path · SkillMapr',
        loadComponent: () => import('./features/corp/pages/learning/learning-form').then(m => m.LearningForm) },
    ],
  },
  {
    path: 'me',
    component: AppShell,
    canActivate: [AuthGuard],
    data: { role: 'USER' },
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', title: 'My dashboard · SkillMapr',
        loadComponent: () => import('./features/me/me-dashboard').then(m => m.MeDashboard) },
      { path: 'skills', title: 'My skills · SkillMapr',
        loadComponent: () => import('./features/me/my-skills').then(m => m.MySkills) },
      { path: 'projects', title: 'Projects · SkillMapr',
        loadComponent: () => import('./features/me/my-projects').then(m => m.MyProjects) },
      { path: 'learning', title: 'Learning · SkillMapr',
        loadComponent: () => import('./features/me/my-learning').then(m => m.MyLearningPage) },
    ],
  },
  { path: 'oauth2/success', component: Oauth2SuccessComponent },
  {
    path: 'unauthorized',
    loadComponent: () => import('./shared/components/unauthorized/unauthorized').then(m => m.UnauthorizedComponent),
  },
  { path: '**', redirectTo: '' },
];
