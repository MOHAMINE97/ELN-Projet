import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { SamplesService } from './samples.service';

describe('SamplesService', () => {
  let service: SamplesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(SamplesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads a sample detail from the protected API endpoint', () => {
    const sample = {
      id: 12,
      reference: 'SIC-2026-012',
      materiau: 'SiC',
      description: null,
      dateCreation: '2026-12-10T10:00:00',
      proprietaireNom: 'Chercheur',
      etapes: [],
      resultats: [],
    };

    service.detail(12).subscribe((response) => expect(response).toEqual(sample));

    const request = http.expectOne('/api/echantillons/12');
    expect(request.request.method).toBe('GET');
    request.flush(sample);
  });

  it('posts process steps and characterization results to their sample endpoints', () => {
    const step = { type: 'RECUIT', dateExecution: '2026-12-10T11:00:00', dureeMinutes: 20 };
    const result = { type: 'EPAISSEUR', dateMesure: '2026-12-10T12:00:00', valeur: 250, unite: 'nm' };

    service.addProcessStep(12, step).subscribe();
    const stepRequest = http.expectOne('/api/echantillons/12/etapes');
    expect(stepRequest.request.method).toBe('POST');
    expect(stepRequest.request.body).toEqual(step);
    stepRequest.flush({ id: 1, ...step });

    service.addCharacterizationResult(12, result).subscribe();
    const resultRequest = http.expectOne('/api/echantillons/12/resultats');
    expect(resultRequest.request.method).toBe('POST');
    expect(resultRequest.request.body).toEqual(result);
    resultRequest.flush({ id: 2, ...result });
  });
});
