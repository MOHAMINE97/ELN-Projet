import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { AuthService } from '../core/auth.service';
import { PageMetadata, SampleSummary } from '../core/models';
import { SamplesService } from '../core/samples.service';

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard implements OnInit {
  private readonly formBuilder = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly samplesService = inject(SamplesService);
  private readonly router = inject(Router);

  readonly user = this.auth.user;
  readonly samples = signal<SampleSummary[]>([]);
  readonly page = signal<PageMetadata | null>(null);
  readonly loading = signal(true);
  readonly creating = signal(false);
  readonly showCreateForm = signal(false);
  readonly error = signal('');
  readonly notice = signal('');

  readonly sampleForm = this.formBuilder.nonNullable.group({
    reference: ['', [Validators.required, Validators.maxLength(255)]],
    materiau: ['', [Validators.required, Validators.maxLength(255)]],
    description: ['', Validators.maxLength(255)],
  });

  ngOnInit(): void {
    this.loadSamples();
  }

  loadSamples(pageNumber = 0): void {
    const user = this.user();
    if (!user) {
      return;
    }

    this.loading.set(true);
    this.error.set('');
    this.samplesService.list(pageNumber, user.role !== 'TECHNICIEN').pipe(
      finalize(() => this.loading.set(false)),
    ).subscribe({
      next: (response) => {
        this.samples.set(response.content);
        this.page.set(response.page);
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error, 'Impossible de charger les échantillons.')),
    });
  }

  submitSample(): void {
    if (this.sampleForm.invalid) {
      this.sampleForm.markAllAsTouched();
      return;
    }

    this.creating.set(true);
    this.error.set('');
    this.notice.set('');
    this.samplesService.create(this.sampleForm.getRawValue()).subscribe({
      next: () => {
        this.creating.set(false);
        this.showCreateForm.set(false);
        this.sampleForm.reset();
        this.notice.set('Échantillon ajouté à votre cahier.');
        this.loadSamples();
      },
      error: (error: unknown) => {
        this.creating.set(false);
        this.error.set(apiErrorMessage(error, "Impossible d'ajouter l'échantillon."));
      },
    });
  }

  changePage(direction: -1 | 1): void {
    const currentPage = this.page();
    if (!currentPage) {
      return;
    }
    this.loadSamples(currentPage.number + direction);
  }

  logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/login');
  }

  get roleLabel(): string {
    switch (this.user()?.role) {
      case 'ADMIN': return 'Administrateur';
      case 'CHERCHEUR': return 'Chercheur';
      default: return 'Technicien';
    }
  }

  get listLabel(): string {
    return this.user()?.role === 'TECHNICIEN' ? 'Mes échantillons' : 'Tous les échantillons';
  }
}
