import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DevisRequest, DevisResponse, Scope, SizingPreview } from './devis.models';

@Injectable({ providedIn: 'root' })
export class DevisService {
  private readonly http = inject(HttpClient);

  preview(scope: Scope): Observable<SizingPreview> {
    return this.http.post<SizingPreview>('/api/devis/preview', scope);
  }

  submit(request: DevisRequest): Observable<DevisResponse> {
    return this.http.post<DevisResponse>('/api/devis', request);
  }
}
