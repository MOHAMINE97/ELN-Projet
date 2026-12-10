import { Routes } from '@angular/router';
import { AuthPage } from './auth-page/auth-page';
import { authGuard } from './core/auth.guard';
import { SampleDetailPage } from './sample-detail/sample-detail';
import { Dashboard } from './dashboard/dashboard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'login', component: AuthPage },
  { path: 'dashboard', component: Dashboard, canActivate: [authGuard] },
  { path: 'samples/:id', component: SampleDetailPage, canActivate: [authGuard] },
  { path: '**', redirectTo: 'dashboard' },
];
