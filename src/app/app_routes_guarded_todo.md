import { Routes } from '@angular/router';
import { LandingPage } from './features/landingPage/pages/landing-page/landing-page';
import { Login } from './features/auth/pages/login/login';
import { Dashboard } from './features/admin/pages/dashboard/dashboard';
import { Signup } from './features/auth/pages/signup/signup';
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
        canActivate: [AuthGuard],
        data: { role: 'user' }
    },
    {
        path: 'admin',
        canActivate: [AuthGuard],
        data: { role: 'super_admin' },
        children: [
            {
                path: 'dashboard',
                component: Dashboard
            }
            // Add more admin routes here
        ]
    },
    // Catch-all route
    {
        path: '**',
        redirectTo: ''
    }
];
