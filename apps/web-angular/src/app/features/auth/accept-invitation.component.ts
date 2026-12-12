import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-accept-invitation',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="gf-container" style="padding: 48px 20px;">
      <div style="max-width: 560px; margin: 0 auto; background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; overflow: hidden;">
        <div style="background: var(--gf-black); color: #fff; padding: 28px 32px; border-bottom: 4px solid var(--gf-red);">
          <span class="gf-badge gf-badge-yellow" style="margin-bottom: 8px;">ACTIVACIÓN DE INVITACIÓN OFICIAL</span>
          <h1 style="font-size: 30px; line-height: 1.05; margin: 0;">ACTIVA TU CUENTA INTERNA GYMFOOD</h1>
        </div>

        <div style="padding: 32px;">
          @if (completed()) {
            <div style="background: #dcfce7; color: #166534; padding: 14px 16px; border-radius: 4px; font-size: 13px; margin-bottom: 20px; font-weight: 600;">
              ✔ Cuenta activada correctamente para <strong>{{ activatedEmail() }}</strong> con rol <strong>{{ activatedRole() }}</strong>.
            </div>
            <a routerLink="/auth" class="gf-btn gf-btn-red" style="width: 100%; display: inline-block; text-align: center;">
              Ir a Iniciar Sesión →
            </a>
          } @else {
            @if (!invitationToken()) {
              <div style="background: #fee2e2; color: #991b1b; padding: 12px 14px; border-radius: 4px; font-size: 13px; margin-bottom: 16px; font-weight: 600;">
                No se detectó un token de invitación válido en el fragmento de la URL (<code>#token=...</code>). Solicita un nuevo enlace al administrador.
              </div>
            }

            @if (errorMsg()) {
              <div style="background: #fee2e2; color: #991b1b; padding: 12px 14px; border-radius: 4px; font-size: 13px; margin-bottom: 16px; font-weight: 600;">
                {{ errorMsg() }}
              </div>
            }

            <form (ngSubmit)="onAccept()" style="display: flex; flex-direction: column; gap: 14px;">
              <div>
                <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Correo Invitado</label>
                <input [(ngModel)]="email" name="email" type="email" required placeholder="colaborador@gymfood.com"
                  style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
              </div>
              <div>
                <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Nombre Completo</label>
                <input [(ngModel)]="fullName" name="fullName" required placeholder="Ej. Camila Torres"
                  style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
              </div>
              <div>
                <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Nueva Contraseña</label>
                <input [(ngModel)]="password" name="password" type="password" required minlength="8"
                  placeholder="Mínimo 8 caracteres, mayúscula, minúscula, número y símbolo"
                  style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
              </div>
              <button
                type="submit"
                [disabled]="loading() || !invitationToken()"
                class="gf-btn gf-btn-red"
                style="width: 100%; margin-top: 6px; padding: 13px;"
              >
                {{ loading() ? 'Activando cuenta en Cognito y PostgreSQL...' : 'Aceptar Invitación y Activar Cuenta →' }}
              </button>
            </form>
          }
        </div>
      </div>
    </div>
  `
})
export class AcceptInvitationComponent implements OnInit {
  private auth = inject(AuthService);

  invitationToken = signal('');
  loading = signal(false);
  completed = signal(false);
  errorMsg = signal('');
  activatedEmail = signal('');
  activatedRole = signal('');

  email = '';
  fullName = '';
  password = '';

  constructor() {
    this.extractAndScrubHashToken();
  }

  ngOnInit(): void {
    if (!this.invitationToken()) {
      this.extractAndScrubHashToken();
    }
  }

  private extractAndScrubHashToken(): void {
    if (typeof window === 'undefined') {
      return;
    }
    const rawHash = window.location.hash || '';
    const fragment = rawHash.startsWith('#') ? rawHash.slice(1) : rawHash;
    const token = new URLSearchParams(fragment).get('token')?.trim() ?? '';

    if (token) {
      this.invitationToken.set(token);
    }

    if (rawHash) {
      window.history.replaceState(null, '', window.location.pathname);
    }
  }

  onAccept(): void {
    const token = this.invitationToken();
    if (!token) {
      this.errorMsg.set('El token de invitación es obligatorio.');
      return;
    }

    this.loading.set(true);
    this.errorMsg.set('');

    this.auth
      .acceptInvitation({
        token,
        email: this.email.trim(),
        fullName: this.fullName.trim(),
        password: this.password
      })
      .subscribe({
        next: (res) => {
          this.loading.set(false);
          this.activatedEmail.set(res.email);
          this.activatedRole.set(res.role);
          this.completed.set(true);
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMsg.set(
            err?.error?.message ||
              err?.error?.error ||
              'No se pudo aceptar la invitación. Verifica el token, correo y requisitos de contraseña.'
          );
        }
      });
  }
}
