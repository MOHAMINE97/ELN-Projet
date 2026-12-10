import { HttpErrorResponse } from '@angular/common/http';

export function apiErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  if (error.status === 0) {
    return "L'API est indisponible. Vérifiez qu'elle est démarrée, puis réessayez.";
  }

  const message = error.error?.message;
  return typeof message === 'string' && message.length > 0 ? message : fallback;
}
