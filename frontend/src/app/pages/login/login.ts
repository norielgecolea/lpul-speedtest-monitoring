import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { errorMessage } from '../../core/format';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  templateUrl: './login.html',
})
export class Login {
  protected readonly username = signal('');
  protected readonly password = signal('');
  protected readonly error = signal<string | null>(null);
  protected readonly loading = signal(false);

  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected async onSubmit(): Promise<void> {
    this.error.set(null);
    const username = this.username().trim();
    const password = this.password();
    if (!username || !password) {
      this.error.set('Username and password are required.');
      return;
    }
    this.loading.set(true);
    try {
      await firstValueFrom(this.auth.login({ username, password }));
      await this.router.navigateByUrl('/dashboard');
    } catch (err) {
      this.error.set(errorMessage(err, 'Sign-in failed.'));
    } finally {
      this.loading.set(false);
    }
  }
}
