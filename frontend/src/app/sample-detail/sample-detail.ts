import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { AuthService } from '../core/auth.service';
import { SamplesService } from '../core/samples.service';
import { SampleDetail } from '../core/models';

const decimalValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = String(control.value ?? '').trim();
  return value === '' || /^-?\d+(?:[.,]\d+)?$/.test(value) ? null : { decimal: true };
};

const positiveNumberValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = String(control.value ?? '').trim();
  if (value === '') {
    return null;
  }
  const parsed = Number(value.replace(',', '.'));
  return Number.isFinite(parsed) && parsed > 0 ? null : { positive: true };
};

const jsonValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = String(control.value ?? '').trim();
  if (value === '') {
    return null;
  }
  try {
    JSON.parse(value);
    return null;
  } catch {
    return { json: true };
  }
};

function optionalNumber(value: string): number | undefined {
  const normalized = value.trim().replace(',', '.');
  return normalized === '' ? undefined : Number(normalized);
}

function optionalText(value: string): string | undefined {
  const normalized = value.trim();
  return normalized === '' ? undefined : normalized;
}

@Component({
  selector: 'app-sample-detail',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './sample-detail.html',
  styleUrl: './sample-detail.scss',
})
export class SampleDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly formBuilder = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly samplesService = inject(SamplesService);

  readonly user = this.auth.user;
  readonly sample = signal<SampleDetail | null>(null);
  readonly sampleId = signal<number | null>(null);
  readonly loading = signal(true);
  readonly savingStep = signal(false);
  readonly savingResult = signal(false);
  readonly showStepForm = signal(false);
  readonly showResultForm = signal(false);
  readonly error = signal('');
  readonly notice = signal('');

  readonly stepTypes = [
    { value: 'DEPOT_PVD', label: 'Dépôt PVD' },
    { value: 'DEPOT_CVD', label: 'Dépôt CVD' },
    { value: 'LITHOGRAPHIE', label: 'Lithographie' },
    { value: 'GRAVURE_PLASMA', label: 'Gravure plasma' },
    { value: 'RECUIT', label: 'Recuit' },
    { value: 'AUTRE', label: 'Autre' },
  ];

  readonly resultTypes = [
    { value: 'EPAISSEUR', label: 'Épaisseur' },
    { value: 'REFLECTOMETRIE', label: 'Réflectométrie' },
    { value: 'ELLIPSOMETRIE', label: 'Ellipsométrie' },
    { value: 'FTIR', label: 'FTIR' },
    { value: 'MEB', label: 'MEB' },
    { value: 'RESISTIVITE', label: 'Résistivité' },
    { value: 'AUTRE', label: 'Autre' },
  ];

  readonly stepForm = this.formBuilder.nonNullable.group({
    type: ['DEPOT_PVD', Validators.required],
    dateExecution: [this.localDateTimeNow(), Validators.required],
    temperatureCelsius: ['', decimalValidator],
    dureeMinutes: ['', [decimalValidator, positiveNumberValidator]],
    pressionMbar: ['', [decimalValidator, positiveNumberValidator]],
    puissancePlasmaWatts: ['', decimalValidator],
    parametresComplementairesJson: ['', jsonValidator],
    notes: [''],
  });

  readonly resultForm = this.formBuilder.nonNullable.group({
    type: ['EPAISSEUR', Validators.required],
    dateMesure: [this.localDateTimeNow(), Validators.required],
    valeur: ['', decimalValidator],
    unite: ['', Validators.maxLength(255)],
    cheminFichierBrut: ['', Validators.maxLength(255)],
    notes: [''],
  });

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const id = Number(params.get('id'));
      if (!Number.isSafeInteger(id) || id < 1) {
        this.router.navigateByUrl('/dashboard');
        return;
      }
      this.sampleId.set(id);
      this.loadSample(id);
    });
  }

  loadSample(id = this.sampleId() ?? undefined): void {
    if (!id) {
      return;
    }

    this.loading.set(true);
    this.error.set('');
    this.samplesService.detail(id).pipe(
      finalize(() => this.loading.set(false)),
    ).subscribe({
      next: (sample) => this.sample.set(sample),
      error: (error: unknown) => this.error.set(apiErrorMessage(error, "Impossible de charger l'échantillon.")),
    });
  }

  submitStep(): void {
    const sample = this.sample();
    if (!sample || this.stepForm.invalid) {
      this.stepForm.markAllAsTouched();
      return;
    }

    const form = this.stepForm.getRawValue();
    this.savingStep.set(true);
    this.error.set('');
    this.notice.set('');
    this.samplesService.addProcessStep(sample.id, {
      type: form.type,
      dateExecution: form.dateExecution,
      temperatureCelsius: optionalNumber(form.temperatureCelsius),
      dureeMinutes: optionalNumber(form.dureeMinutes),
      pressionMbar: optionalNumber(form.pressionMbar),
      puissancePlasmaWatts: optionalNumber(form.puissancePlasmaWatts),
      parametresComplementairesJson: optionalText(form.parametresComplementairesJson),
      notes: optionalText(form.notes),
    }).pipe(
      finalize(() => this.savingStep.set(false)),
    ).subscribe({
      next: () => {
        this.showStepForm.set(false);
        this.stepForm.reset({
          type: 'DEPOT_PVD',
          dateExecution: this.localDateTimeNow(),
          temperatureCelsius: '',
          dureeMinutes: '',
          pressionMbar: '',
          puissancePlasmaWatts: '',
          parametresComplementairesJson: '',
          notes: '',
        });
        this.notice.set('Étape de procédé ajoutée.');
        this.loadSample(sample.id);
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error, "Impossible d'ajouter l'étape.")),
    });
  }

  submitResult(): void {
    const sample = this.sample();
    if (!sample || this.resultForm.invalid) {
      this.resultForm.markAllAsTouched();
      return;
    }

    const form = this.resultForm.getRawValue();
    this.savingResult.set(true);
    this.error.set('');
    this.notice.set('');
    this.samplesService.addCharacterizationResult(sample.id, {
      type: form.type,
      dateMesure: form.dateMesure,
      valeur: optionalNumber(form.valeur),
      unite: optionalText(form.unite),
      cheminFichierBrut: optionalText(form.cheminFichierBrut),
      notes: optionalText(form.notes),
    }).pipe(
      finalize(() => this.savingResult.set(false)),
    ).subscribe({
      next: () => {
        this.showResultForm.set(false);
        this.resultForm.reset({
          type: 'EPAISSEUR',
          dateMesure: this.localDateTimeNow(),
          valeur: '',
          unite: '',
          cheminFichierBrut: '',
          notes: '',
        });
        this.notice.set('Résultat de caractérisation ajouté.');
        this.loadSample(sample.id);
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error, "Impossible d'ajouter le résultat.")),
    });
  }

  formatStepType(type: string): string {
    return this.stepTypes.find((item) => item.value === type)?.label ?? type;
  }

  formatResultType(type: string): string {
    return this.resultTypes.find((item) => item.value === type)?.label ?? type;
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

  private localDateTimeNow(): string {
    const now = new Date();
    const offset = now.getTimezoneOffset() * 60_000;
    return new Date(now.getTime() - offset).toISOString().slice(0, 16);
  }
}
