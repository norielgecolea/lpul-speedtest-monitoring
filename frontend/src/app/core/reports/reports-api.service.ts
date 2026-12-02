import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface AgentDay {
  code: string;
  name: string;
  location: string | null;
  reported: boolean;
  testedAt: string | null;
  downloadMbps: number | null;
  uploadMbps: number | null;
  pingMs: number | null;
  jitterMs: number | null;
  sampleCount: number;
  isp: string | null;
  serverName: string | null;
  resultUrl: string | null;
}

export interface DaySummary {
  date: string;
  downloadMbps: number | null;
  uploadMbps: number | null;
  pingMs: number | null;
  reportingAgents: number;
  expectedAgents: number;
  missingAgentCodes: string[];
  spreadMbps: number | null;
  agents: AgentDay[];
}

export interface AgentTrend {
  code: string;
  name: string;
  downloadMbps: (number | null)[];
}

export interface Trend {
  dates: string[];
  consolidatedDownloadMbps: (number | null)[];
  agents: AgentTrend[];
}

export interface SpeedReportRow {
  id: number;
  agentCode: string;
  agentName: string;
  location: string | null;
  testedAt: string;
  receivedAt: string;
  downloadMbps: number;
  uploadMbps: number;
  pingMs: number | null;
  jitterMs: number | null;
  packetLoss: number | null;
  isp: string | null;
  serverName: string | null;
  serverLocation: string | null;
  externalIp: string | null;
  resultUrl: string | null;
}

@Injectable({ providedIn: 'root' })
export class ReportsApiService {
  private readonly http = inject(HttpClient);

  summary(date: string): Observable<DaySummary> {
    return this.http.get<DaySummary>(`${environment.apiBaseUrl}/reports/summary`, {
      params: new HttpParams().set('date', date),
    });
  }

  trend(end: string, days = 14): Observable<Trend> {
    return this.http.get<Trend>(`${environment.apiBaseUrl}/reports/trend`, {
      params: new HttpParams().set('end', end).set('days', String(days)),
    });
  }

  list(from: string, to: string, agentCode: string): Observable<SpeedReportRow[]> {
    let params = new HttpParams().set('from', from).set('to', to);
    if (agentCode) {
      params = params.set('agentCode', agentCode);
    }
    return this.http.get<SpeedReportRow[]>(`${environment.apiBaseUrl}/reports`, { params });
  }
}
