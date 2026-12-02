import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AgentRecord, AgentsApiService } from '../../core/agents/agents-api.service';
import { errorMessage, formatWhen } from '../../core/format';

@Component({
  selector: 'app-agents',
  imports: [FormsModule],
  templateUrl: './agents.html',
})
export class Agents {
  private readonly api = inject(AgentsApiService);

  protected readonly agents = signal<AgentRecord[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly loading = signal(false);
  protected readonly code = signal('');
  protected readonly name = signal('');
  protected readonly location = signal('');
  protected readonly editingId = signal<number | null>(null);
  protected readonly editName = signal('');
  protected readonly editLocation = signal('');
  protected readonly revealedCode = signal<string | null>(null);
  protected readonly revealedKey = signal<string | null>(null);
  protected readonly copied = signal(false);
  protected readonly formatWhen = formatWhen;

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      this.agents.set(await firstValueFrom(this.api.list()));
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not load agent PCs.'));
    } finally {
      this.loading.set(false);
    }
  }

  protected async create(): Promise<void> {
    this.error.set(null);
    try {
      const created = await firstValueFrom(
        this.api.create({ code: this.code(), name: this.name(), location: this.location() }),
      );
      this.code.set('');
      this.name.set('');
      this.location.set('');
      this.showKey(created.agent.code, created.apiKey);
      await this.load();
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not add the agent PC.'));
    }
  }

  protected beginEdit(agent: AgentRecord): void {
    this.editingId.set(agent.id);
    this.editName.set(agent.name);
    this.editLocation.set(agent.location ?? '');
  }

  protected async saveEdit(agent: AgentRecord): Promise<void> {
    this.error.set(null);
    try {
      await firstValueFrom(
        this.api.update(agent.id, {
          name: this.editName(),
          location: this.editLocation(),
          active: agent.active,
        }),
      );
      this.editingId.set(null);
      await this.load();
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not update the agent PC.'));
    }
  }

  protected async toggle(agent: AgentRecord): Promise<void> {
    this.error.set(null);
    try {
      await firstValueFrom(
        this.api.update(agent.id, {
          name: agent.name,
          location: agent.location ?? '',
          active: !agent.active,
        }),
      );
      await this.load();
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not update the agent PC.'));
    }
  }

  protected async remove(agent: AgentRecord): Promise<void> {
    const confirmed = window.confirm(
      `Remove ${agent.code}? This PC will stop posting, and its speed test history will be deleted.`,
    );
    if (!confirmed) {
      return;
    }
    this.error.set(null);
    try {
      await firstValueFrom(this.api.remove(agent.id));
      if (this.editingId() === agent.id) {
        this.editingId.set(null);
      }
      if (this.revealedCode() === agent.code) {
        this.revealedCode.set(null);
        this.revealedKey.set(null);
      }
      await this.load();
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not remove the agent PC.'));
    }
  }

  protected async rotate(agent: AgentRecord): Promise<void> {
    this.error.set(null);
    try {
      const rotated = await firstValueFrom(this.api.rotateKey(agent.id));
      this.showKey(rotated.agent.code, rotated.apiKey);
    } catch (err) {
      this.error.set(errorMessage(err, 'Could not rotate the agent key.'));
    }
  }

  protected setupText(): string {
    const key = this.revealedKey() ?? '';
    const origin = window.location.origin;
    return [
      `BASE_URL=${origin}/internet-speed`,
      `AGENT_KEY=${key}`,
    ].join('\n');
  }

  protected async copySetup(): Promise<void> {
    await navigator.clipboard.writeText(this.setupText());
    this.copied.set(true);
  }

  private showKey(code: string, key: string): void {
    this.revealedCode.set(code);
    this.revealedKey.set(key);
    this.copied.set(false);
  }
}
