import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { AdminUsersService } from '../core/admin-users.service';
import { AuthService } from '../core/auth.service';
import { AdminUser, PageMetadata, UserRole } from '../core/models';

@Component({
  selector: 'app-admin-users',
  imports: [RouterLink],
  templateUrl: './admin-users.html',
  styleUrl: './admin-users.scss',
})
export class AdminUsersPage implements OnInit {
  private readonly adminUsersService = inject(AdminUsersService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly user = this.auth.user;
  readonly users = signal<AdminUser[]>([]);
  readonly page = signal<PageMetadata | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly notice = signal('');
  readonly savingUserIds = signal<ReadonlySet<number>>(new Set());

  readonly roles: { value: UserRole; label: string }[] = [
    { value: 'TECHNICIEN', label: 'Technicien' },
    { value: 'CHERCHEUR', label: 'Chercheur' },
    { value: 'ADMIN', label: 'Administrateur' },
  ];

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(pageNumber = 0): void {
    this.loading.set(true);
    this.error.set('');
    this.adminUsersService.list(pageNumber).pipe(
      finalize(() => this.loading.set(false)),
    ).subscribe({
      next: (response) => {
        this.users.set(response.content);
        this.page.set(response.page);
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error, 'Impossible de charger les utilisateurs.')),
    });
  }

  changeRole(target: AdminUser, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const role = select.value as UserRole;

    if (target.id === this.user()?.userId) {
      select.value = target.role;
      this.error.set('Vous ne pouvez pas modifier votre propre rôle.');
      return;
    }

    if (!this.roles.some((item) => item.value === role) || role === target.role) {
      select.value = target.role;
      return;
    }

    this.error.set('');
    this.notice.set('');
    this.savingUserIds.update((ids) => new Set(ids).add(target.id));
    this.adminUsersService.updateRole(target.id, role).pipe(
      finalize(() => this.savingUserIds.update((ids) => {
        const next = new Set(ids);
        next.delete(target.id);
        return next;
      })),
    ).subscribe({
      next: () => {
        this.users.update((users) => users.map((item) =>
          item.id === target.id ? { ...item, role } : item,
        ));
        this.notice.set(`Le rôle de ${target.nom} a été modifié.`);
      },
      error: (error: unknown) => {
        select.value = target.role;
        this.error.set(apiErrorMessage(error, 'Impossible de modifier ce rôle.'));
      },
    });
  }

  changePage(direction: -1 | 1): void {
    const currentPage = this.page();
    if (!currentPage) {
      return;
    }
    this.loadUsers(currentPage.number + direction);
  }

  roleLabel(role: UserRole): string {
    return this.roles.find((item) => item.value === role)?.label ?? role;
  }

  logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/login');
  }
}
