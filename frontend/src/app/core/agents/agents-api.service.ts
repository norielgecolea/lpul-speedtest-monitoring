import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface AgentRecord {
  id: number;
  code: string;
  name: string;
  location: string | null;
  active: boolean;
  createdAt: string;
  lastReportedAt: string | null;
}

export interface AgentSecret {
  agent: AgentRecord;
  apiKey: string;
}

export interface AgentDraft {
  code: string;
  name: string;
  location: string;
}

export interface AgentUpdate {
  name: string;
  location: string;
  active: boolean;
}

@Injectable({ providedIn: 'root' })
export class AgentsApiService {
  private readonly http = inject(HttpClient);

  list(): Observable<AgentRecord[]> {
    return this.http.get<AgentRecord[]>(`${environment.apiBaseUrl}/agents`);
  }

  create(draft: AgentDraft): Observable<AgentSecret> {
    return this.http.post<AgentSecret>(`${environment.apiBaseUrl}/agents`, {
      code: draft.code,
      name: draft.name,
      location: draft.location || null,
    });
  }

  update(id: number, body: AgentUpdate): Observable<AgentRecord> {
    return this.http.put<AgentRecord>(`${environment.apiBaseUrl}/agents/${id}`, body);
  }

  rotateKey(id: number): Observable<AgentSecret> {
    return this.http.post<AgentSecret>(`${environment.apiBaseUrl}/agents/${id}/rotate-key`, {});
  }

  remove(id: number): Observable<{ message: string }> {
    return this.http.delete<{ message: string }>(`${environment.apiBaseUrl}/agents/${id}`);
  }
}
