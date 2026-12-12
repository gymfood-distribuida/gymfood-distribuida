import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-auth',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="gf-container" style="padding: 48px 20px;">
      <div style="max-width: 960px; margin: 0 auto; background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; overflow: hidden; display: grid; grid-template-columns: 1fr 1.1fr;">

        <!-- Columna Izquierda Oscura -->
        <div style="background: var(--gf-black); color: #fff; padding: 40px; display: flex; flex-direction: column; justify-content: space-between;">
          <div>
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px;">
              <span class="gf-heading" style="font-size: 26px; font-weight: 800;">GYM<span style="color: var(--gf-red);">FOOD</span></span>
              <span class="gf-badge gf-badge-green">UIO · VERIFICADO</span>
            </div>
            <h2 style="font-size: 38px; line-height: 1.05; margin-bottom: 16px;">ENTRENA CON EL RESPALDO DE NUTRICIÓN REAL</h2>
            <ul style="list-style: none; display: flex; flex-direction: column; gap: 12px; font-size: 13px; color: #d4d4d8;">
              <li>✔ Autenticación segura vía <strong>AWS Cognito PKCE</strong> y <strong>MS-01 Auth (PostgreSQL)</strong>.</li>
              <li>✔ Rol autoritativo resuelto desde base de datos en tiempo real.</li>
              <li>✔ Altas internas de <strong>JEFE</strong> y <strong>EMPLEADO</strong> protegidas mediante invitación Saga.</li>
            </ul>
          </div>
          <div style="font-size: 11px; color: #a1a1aa; border-top: 1px solid #27272a; padding-top: 14px;">
            Local físico Quito · Hernán Cortés N58-203 y Av. Amazonas
          </div>
        </div>

        <!-- Columna Derecha -->
        <div style="padding: 40px;">
          @if (auth.useCognito) {
            <div style="margin-bottom: 20px;">
              <span class="gf-badge gf-badge-yellow" style="margin-bottom: 10px;">AWS COGNITO · OAUTH2 + PKCE</span>
              <h3 style="font-size: 28px; line-height: 1.1; margin-bottom: 10px;">ACCESO UNIFICADO GYMFOOD</h3>
              <p style="font-size: 13px; color: var(--gf-muted); line-height: 1.5;">
                Inicia sesión de forma segura mediante Cognito Hosted UI sin secretos en el navegador. Si eres cliente nuevo, tu perfil se sincronizará automáticamente con rol <strong>CLIENTE</strong>.
              </p>
            </div>

            <div style="display: flex; flex-direction: column; gap: 12px; margin-top: 24px;">
              <button (click)="onCognitoLogin()" class="gf-btn gf-btn-red" style="width: 100%; padding: 14px;">
                Ingresar con AWS Cognito (PKCE) →
              </button>
              <button (click)="onCognitoSignup()" class="gf-btn gf-btn-outline" style="width: 100%; padding: 13px;">
                Crear Cuenta Cliente en Cognito
              </button>
            </div>

            <div style="background: var(--gf-bg); padding: 12px; border-radius: 4px; font-size: 12px; color: var(--gf-muted); margin-top: 20px; line-height: 1.5;">
              ¿Recibiste una invitación de <strong>JEFE</strong> o <strong>EMPLEADO</strong>? Abre el enlace enviado a tu correo (<code>/invitation/accept#token=...</code>) para activar tu acceso antes de iniciar sesión.
            </div>
          } @else {
            <div style="display: flex; border-bottom: 2px solid var(--gf-border); margin-bottom: 24px;">
              <button (click)="mode.set('register')"
                [style.border-bottom]="mode() === 'register' ? '3px solid var(--gf-red)' : '3px solid transparent'"
                [style.color]="mode() === 'register' ? 'var(--gf-black)' : 'var(--gf-muted)'"
                style="flex: 1; padding: 10px; background: none; border: none; font-weight: 800; cursor: pointer; text-transform: uppercase;">
                Crear Cuenta
              </button>
              <button (click)="mode.set('login')"
                [style.border-bottom]="mode() === 'login' ? '3px solid var(--gf-red)' : '3px solid transparent'"
                [style.color]="mode() === 'login' ? 'var(--gf-black)' : 'var(--gf-muted)'"
                style="flex: 1; padding: 10px; background: none; border: none; font-weight: 800; cursor: pointer; text-transform: uppercase;">
                Iniciar Sesión
              </button>
            </div>

            @if (errorMsg()) {
              <div style="background: #fee2e2; color: #991b1b; padding: 10px 14px; border-radius: 4px; font-size: 13px; margin-bottom: 16px; font-weight: 600;">
                {{ errorMsg() }}
              </div>
            }

            @if (mode() === 'register') {
              <form (ngSubmit)="onRegister()" style="display: flex; flex-direction: column; gap: 14px;">
                <div>
                  <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Nombre Completo</label>
                  <input [(ngModel)]="fullName" name="fullName" required placeholder="Ej. Esteban Paredes"
                    style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
                </div>
                <div>
                  <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Correo Electrónico</label>
                  <input [(ngModel)]="email" name="email" type="email" required placeholder="esteban@gymfood.com"
                    style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
                </div>
                <div>
                  <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Contraseña</label>
                  <input [(ngModel)]="password" name="password" type="password" required placeholder="Mínimo 8 caracteres"
                    style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
                </div>
                <div>
                  <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Rol de Cuenta</label>
                  <select [(ngModel)]="role" name="role"
                    style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px; background: #fff;">
                    <option value="CLIENTE">CLIENTE (Atleta / Comprador)</option>
                    <option value="ADMIN">ADMIN (Administrador GymFood)</option>
                  </select>
                </div>
                <button type="submit" [disabled]="loading()" class="gf-btn gf-btn-red" style="width: 100%; margin-top: 6px; padding: 13px;">
                  {{ loading() ? 'Registrando en MS-01...' : 'Activar mi cuenta GymFood →' }}
                </button>
              </form>
            } @else {
              <form (ngSubmit)="onLogin()" style="display: flex; flex-direction: column; gap: 14px;">
                <div>
                  <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Correo Electrónico</label>
                  <input [(ngModel)]="email" name="loginEmail" type="email" required placeholder="tu.correo@gymfood.com"
                    style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
                </div>
                <div>
                  <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Contraseña</label>
                  <input [(ngModel)]="password" name="loginPassword" type="password" required placeholder="••••••••"
                    style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
                </div>
                <button type="submit" [disabled]="loading()" class="gf-btn gf-btn-red" style="width: 100%; margin-top: 6px; padding: 13px;">
                  {{ loading() ? 'Validando credenciales...' : 'Ingresar a GymFood →' }}
                </button>
              </form>
            }

            <div style="border-top: 1px solid var(--gf-border); margin-top: 20px; padding-top: 16px;">
              <button (click)="onCognitoLogin()" type="button" class="gf-btn gf-btn-outline" style="width: 100%; padding: 10px; font-size: 12px;">
                O ingresar vía AWS Cognito Hosted UI (PKCE)
              </button>
            </div>
          }
        </div>
      </div>
    </div>
  `
})
export class AuthComponent {
  auth = inject(AuthService);
  private router = inject(Router);

  mode = signal<'register' | 'login'>('login');
  loading = signal(false);
  errorMsg = signal('');

  fullName = '';
  email = '';
  password = '';
  role: 'CLIENTE' | 'ADMIN' = 'CLIENTE';

  onCognitoLogin(): void {
    this.auth.startCognitoLogin('login');
  }

  onCognitoSignup(): void {
    this.auth.startCognitoLogin('signup');
  }

  onRegister(): void {
    this.loading.set(true);
    this.errorMsg.set('');
    this.auth.register({
      fullName: this.fullName,
      email: this.email,
      password: this.password,
      role: this.role
    }).subscribe({
      next: () => {
        this.loading.set(false);
        void this.router.navigate(['/notificaciones']);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMsg.set(err?.error?.message || 'Error al registrar usuario en MS-01 (:8081). Verifica que el servicio esté encendido.');
      }
    });
  }

  onLogin(): void {
    this.loading.set(true);
    this.errorMsg.set('');
    this.auth.login({
      email: this.email,
      password: this.password
    }).subscribe({
      next: (session) => {
        this.loading.set(false);
        const role = session.role?.toUpperCase();
        if (role === 'ADMIN' || role === 'JEFE') {
          void this.router.navigate(['/admin']);
        } else {
          void this.router.navigate(['/tienda']);
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMsg.set(err?.error?.message || 'Credenciales inválidas o MS-01 (:8081) desconectado.');
      }
    });
  }
}
