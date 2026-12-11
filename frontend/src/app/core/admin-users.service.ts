import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AdminUser, PagedResponse, UserRole } from './models';

@Injectable({ providedIn: 'root' })
export class AdminUsersService {
  private readonly http = inject(HttpClient);

  list(page: number): Observable<PagedResponse<AdminUser>> {
    const params = new HttpParams().set('page', page).set('size', 20);
    return this.http.get<PagedResponse<AdminUser>>('/api/admin/utilisateurs', { params });
  }

  updateRole(userId: number, role: UserRole): Observable<void> {
    return this.http.patch<void>(`/api/admin/utilisateurs/${userId}/role`, { role });
  }
}
