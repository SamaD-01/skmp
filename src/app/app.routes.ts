import { Routes } from '@angular/router';
import { LandingPage } from './features/landingPage/pages/landing-page/landing-page';
import { Login } from './features/auth/pages/login/login';
import { Dashboard } from './features/admin/pages/dashboard/dashboard';
import { Dashboard as CorpDashboard } from './features/corp/pages/dashboard/dashboard';
import { Signup } from './features/auth/pages/signup/signup';
import { Oauth2SuccessComponent } from './features/auth/components/oauth2-success/oauth2-success';
import { AuthGuard, GuestGuard } from './core/guards/auth.guard';

export const routes: Routes = [
    {
        path: '',
        component: LandingPage
    },
    {
        path: 'auth',
        canActivate: [GuestGuard], // Only allow access if not authenticated
        children: [
            {
                path: 'login',
                component: Login
            },
            {
                path: 'register', 
                component: Signup
            }
        ]
    },
    // Legacy routes for backward compatibility
    {
        path: 'login',
        redirectTo: '/auth/login',
        pathMatch: 'full'
    },
    {
        path: 'register',
        redirectTo: '/auth/register',
        pathMatch: 'full'
    },
    // Protected routes requiring authentication
    {
        path: 'dashboard',
        component: Dashboard,
        canActivate: [AuthGuard]
    },
    {
        path: 'admin',
        canActivate: [AuthGuard],
        data: { role: 'SUPER_ADMIN' },
        children: [
            {
                path: 'dashboard',
                component: Dashboard
            }
        ]
    },
    {
        path: 'corp',
        canActivate: [AuthGuard],
        data: { role: 'COMPANY_ADMIN' },
        children: [
            {
                path: 'dashboard',
                component: CorpDashboard
            }
        ]
    },
    {
        path: 'oauth2/success',
        component: Oauth2SuccessComponent
    },
    {
        path: 'unauthorized',
        loadComponent: () => import('./shared/components/unauthorized/unauthorized').then(m => m.UnauthorizedComponent)
    },
    // Catch-all route
    {
        path: '**',
        redirectTo: ''
    }
];
