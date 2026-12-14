export type UserRole = 'ADMIN' | 'CHERCHEUR' | 'TECHNICIEN';

export interface User {
  userId: number;
  email: string;
  nom: string;
  role: UserRole;
}

export interface AdminUser {
  id: number;
  email: string;
  nom: string;
  role: UserRole;
}

export interface AuthResponse extends User {
  token: string;
  expiresAt: string;
}

export interface AuthCredentials {
  email: string;
  motDePasse: string;
}

export interface RegisterRequest extends AuthCredentials {
  nom: string;
}

export interface SampleSummary {
  id: number;
  reference: string;
  materiau: string;
  dateCreation: string;
  proprietaireNom: string;
}

export interface ProcessStep {
  id: number;
  type: string;
  dateExecution: string;
  temperatureCelsius: number | null;
  dureeMinutes: number | null;
  pressionMbar: number | null;
  puissancePlasmaWatts: number | null;
  parametresComplementairesJson: string | null;
  notes: string | null;
}

export interface CharacterizationResult {
  id: number;
  type: string;
  dateMesure: string;
  valeur: number | null;
  unite: string | null;
  cheminFichierBrut: string | null;
  notes: string | null;
}

export interface SampleDetail extends SampleSummary {
  description: string | null;
  etapes: ProcessStep[];
  resultats: CharacterizationResult[];
}

export interface PageMetadata {
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PagedResponse<T> {
  content: T[];
  page: PageMetadata;
}

export interface CreateSampleRequest {
  reference: string;
  materiau: string;
  description: string;
}

export interface CreateProcessStepRequest {
  type: string;
  dateExecution: string;
  temperatureCelsius?: number;
  dureeMinutes?: number;
  pressionMbar?: number;
  puissancePlasmaWatts?: number;
  parametresComplementairesJson?: string;
  notes?: string;
}

export interface CreateCharacterizationResultRequest {
  type: string;
  dateMesure: string;
  valeur?: number;
  unite?: string;
  cheminFichierBrut?: string;
  notes?: string;
}
