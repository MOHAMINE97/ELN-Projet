import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminUsersService } from './admin-users.service';

describe('AdminUsersService', () => {
  let service: AdminUsersService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AdminUsersService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads one page of users from the admin API', () => {
    const response = {
      content: [{ id: 8, email: 'user@lab.fr', nom: 'Utilisateur', role: 'TECHNICIEN' }],
      page: { number: 1, size: 20, totalElements: 21, totalPages: 2 },
    };

    service.list(1).subscribe((users) => expect(users).toEqual(response));

    const request = http.expectOne((req) =>
      req.url === '/api/admin/utilisateurs' && req.params.get('page') === '1' && req.params.get('size') === '20',
    );
    expect(request.request.method).toBe('GET');
    request.flush(response);
  });

  it('updates a user role using the admin API', () => {
    service.updateRole(8, 'CHERCHEUR').subscribe();

    const request = http.expectOne('/api/admin/utilisateurs/8/role');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ role: 'CHERCHEUR' });
    request.flush(null);
  });
});
