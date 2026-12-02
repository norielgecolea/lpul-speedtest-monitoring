import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AgentRecord, AgentsApiService } from '../../core/agents/agents-api.service';
import { errorMessage, formatMbps, formatMs, formatWhen, manilaToday, shiftDate } from '../../core/format';
import { ReportsApiService, SpeedReportRow } from '../../core/reports/reports-api.service';

@Component({
  selector: 'app-reports',
  imports: [FormsModule],
  templateUrl: './reports.html',
})
export class Reports {
  private readonly reportsApi = inject(ReportsApiService);
  private readonly agentsApi = inject(AgentsApiService);

  protected readonly from = signal(shiftDate(manilaToday(), -6));
  protected readonly to = signal(manilaToday());
  protected readonly agentCode = signal('');
  protected readonly agents = signal<AgentRecord[]>([]);
  protected readonly rows = signal<SpeedReportRow[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly loading = signal(false);
  protected readonly formatMbps = formatMbps;
  protected readonly formatMs = formatMs;
  protected readonly formatWhen = formatWhen;

  constructor() {
    void this.loadAgents();
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      this.rows.set(
        await firstValueFrom(this.reportsApi.list(this.from(), this.to(), this.agentCode())),
      );
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not load reports.'));
    } finally {
      this.loading.set(false);
    }
  }

  private async loadAgents(): Promise<void> {
    try {
      this.agents.set(await firstValueFrom(this.agentsApi.list()));
    } catch {
      this.agents.set([]);
    }
  }
}
