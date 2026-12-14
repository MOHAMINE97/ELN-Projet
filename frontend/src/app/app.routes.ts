import { Routes } from '@angular/router';
import { AuthPage } from './auth-page/auth-page';
import { authGuard } from './core/auth.guard';
import { adminGuard } from './core/admin.guard';
import { AdminUsersPage } from './admin-users/admin-users';
import { SampleDetailPage } from './sample-detail/sample-detail';
import { Dashboard } from './dashboard/dashboard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'login', component: AuthPage },
  { path: 'dashboard', component: Dashboard, canActivate: [authGuard] },
  { path: 'admin/users', component: AdminUsersPage, canActivate: [adminGuard] },
  { path: 'samples/:id', component: SampleDetailPage, canActivate: [authGuard] },
  { path: '**', redirectTo: 'dashboard' },
];
