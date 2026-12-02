import { Component, OnDestroy, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { errorMessage, formatMbps, formatMs, formatWhen, manilaToday } from '../../core/format';
import { DaySummary, ReportsApiService, Trend } from '../../core/reports/reports-api.service';

interface ChartPoint {
  x: number;
  y: number;
}

interface ChartLine {
  code: string;
  color: string;
  points: ChartPoint[];
  segments: string[];
}

interface ChartModel {
  width: number;
  height: number;
  maxLabel: string;
  lines: ChartLine[];
  labels: { x: number; text: string }[];
}

const COLORS = ['#9f1239', '#b45309', '#1e3a5f', '#0369a1'];

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule],
  templateUrl: './dashboard.html',
})
export class Dashboard implements OnDestroy {
  private readonly api = inject(ReportsApiService);
  private readonly timer = window.setInterval(() => void this.load(), 60_000);

  protected readonly date = signal(manilaToday());
  protected readonly summary = signal<DaySummary | null>(null);
  protected readonly trend = signal<Trend | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly loading = signal(false);

  protected readonly formatMbps = formatMbps;
  protected readonly formatMs = formatMs;
  protected readonly formatWhen = formatWhen;

  protected readonly chart = computed<ChartModel | null>(() => buildChart(this.trend()));

  constructor() {
    void this.load();
  }

  ngOnDestroy(): void {
    window.clearInterval(this.timer);
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      const date = this.date();
      const [summary, trend] = await Promise.all([
        firstValueFrom(this.api.summary(date)),
        firstValueFrom(this.api.trend(date, 14)),
      ]);
      this.summary.set(summary);
      this.trend.set(trend);
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not load the speed reports.'));
    } finally {
      this.loading.set(false);
    }
  }
}

function buildChart(trend: Trend | null): ChartModel | null {
  if (!trend || trend.dates.length === 0) {
    return null;
  }
  const numbers: number[] = [];
  for (const agent of trend.agents) {
    for (const value of agent.downloadMbps) {
      if (value != null) {
        numbers.push(value);
      }
    }
  }
  if (numbers.length === 0) {
    return null;
  }
  const width = 640;
  const height = 220;
  const padL = 44;
  const padR = 12;
  const padT = 16;
  const padB = 28;
  const max = Math.max(10, ...numbers);
  const innerW = width - padL - padR;
  const innerH = height - padT - padB;
  const xAt = (index: number) =>
    trend.dates.length === 1 ? padL + innerW / 2 : padL + (innerW * index) / (trend.dates.length - 1);
  const yAt = (value: number) => padT + innerH - (value / max) * innerH;
  const lines = trend.agents.map((agent, agentIndex) => {
    const slots = agent.downloadMbps.map((value, index) =>
      value == null ? null : { x: xAt(index), y: yAt(value) },
    );
    const points = slots.filter((point): point is ChartPoint => point != null);
    return {
      code: agent.code,
      color: COLORS[agentIndex % COLORS.length],
      points,
      segments: lineSegments(slots),
    };
  });
  return {
    width,
    height,
    maxLabel: max.toFixed(0),
    lines,
    labels: trend.dates.map((date, index) => ({ x: xAt(index), text: date.slice(5) })),
  };
}

function lineSegments(slots: (ChartPoint | null)[]): string[] {
  const segments: string[] = [];
  let current: string[] = [];
  const flush = () => {
    if (current.length > 1) {
      segments.push(current.join(' '));
    }
    current = [];
  };
  for (const point of slots) {
    if (!point) {
      flush();
      continue;
    }
    current.push(`${point.x},${point.y}`);
  }
  flush();
  return segments;
}
