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
              <li>✔ Conexión directa a <strong>MS-01 Auth (PostgreSQL)</strong>.</li>
              <li>✔ Disparo automático de bienvenida hacia <strong>MS-08 + n8n</strong>.</li>
              <li>✔ Acceso inmediato a catálogo y panel de auditoría.</li>
            </ul>
          </div>
          <div style="font-size: 11px; color: #a1a1aa; border-top: 1px solid #27272a; padding-top: 14px;">
            Local físico Quito · Hernán Cortés N58-203 y Av. Amazonas
          </div>
        </div>

        <!-- Columna Derecha Formulario -->
        <div style="padding: 40px;">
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
              <div style="background: var(--gf-bg); padding: 10px; border-radius: 4px; font-size: 11px; color: var(--gf-muted);">
                Al registrarte se invocará automáticamente <code>MS-08</code> para despachar tu notificación de bienvenida a <code>n8n</code>.
              </div>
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
        </div>
      </div>
    </div>
  `
})
export class AuthComponent {
  private auth = inject(AuthService);
  private router = inject(Router);

  mode = signal<'register' | 'login'>('register');
  loading = signal(false);
  errorMsg = signal('');

  fullName = '';
  email = '';
  password = '';
  role: 'CLIENTE' | 'ADMIN' = 'CLIENTE';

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
        this.router.navigate(['/notificaciones']);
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
      next: () => {
        this.loading.set(false);
        this.router.navigate(['/tienda']);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMsg.set(err?.error?.message || 'Credenciales inválidas o MS-01 (:8081) desconectado.');
      }
    });
  }
}