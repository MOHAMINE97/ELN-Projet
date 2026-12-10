import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CharacterizationResult,
  CreateCharacterizationResultRequest,
  CreateProcessStepRequest,
  CreateSampleRequest,
  PagedResponse,
  ProcessStep,
  SampleDetail,
  SampleSummary,
} from './models';

@Injectable({ providedIn: 'root' })
export class SamplesService {
  private readonly http = inject(HttpClient);

  list(page: number, allSamples: boolean): Observable<PagedResponse<SampleSummary>> {
    const params = new HttpParams().set('page', page).set('size', 10);
    const endpoint = allSamples ? '/api/echantillons' : '/api/echantillons/mine';
    return this.http.get<PagedResponse<SampleSummary>>(endpoint, { params });
  }

  create(request: CreateSampleRequest): Observable<unknown> {
    return this.http.post('/api/echantillons', request);
  }

  detail(id: number): Observable<SampleDetail> {
    return this.http.get<SampleDetail>(`/api/echantillons/${id}`);
  }

  addProcessStep(id: number, request: CreateProcessStepRequest): Observable<ProcessStep> {
    return this.http.post<ProcessStep>(`/api/echantillons/${id}/etapes`, request);
  }

  addCharacterizationResult(
    id: number,
    request: CreateCharacterizationResultRequest,
  ): Observable<CharacterizationResult> {
    return this.http.post<CharacterizationResult>(`/api/echantillons/${id}/resultats`, request);
  }
}
