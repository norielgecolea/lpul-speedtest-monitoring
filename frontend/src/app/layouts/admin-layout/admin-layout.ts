import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { errorMessage } from '../../core/format';

@Component({
  selector: 'app-admin-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule],
  templateUrl: './admin-layout.html',
})
export class AdminLayout {
  protected readonly auth = inject(AuthService);
  protected readonly showPassword = signal(false);
  protected readonly currentPassword = signal('');
  protected readonly newPassword = signal('');
  protected readonly passwordMessage = signal<string | null>(null);
  protected readonly passwordError = signal<string | null>(null);
  protected readonly savingPassword = signal(false);

  protected logout(): void {
    this.auth.logout();
  }

  protected async changePassword(): Promise<void> {
    this.passwordError.set(null);
    this.passwordMessage.set(null);
    this.savingPassword.set(true);
    try {
      await firstValueFrom(
        this.auth.changePassword({
          currentPassword: this.currentPassword(),
          newPassword: this.newPassword(),
        }),
      );
      this.currentPassword.set('');
      this.newPassword.set('');
      this.passwordMessage.set('Password updated.');
    } catch (err) {
      this.passwordError.set(errorMessage(err, 'Could not change the password.'));
    } finally {
      this.savingPassword.set(false);
    }
  }
}
