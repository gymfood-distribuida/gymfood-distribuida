import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-callback',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="gf-container" style="padding: 64px 20px;">
      <div style="max-width: 520px; margin: 0 auto; background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; padding: 36px; text-align: center;">
        <span class="gf-badge gf-badge-yellow" style="margin-bottom: 12px;">AWS COGNITO · OAUTH2 PKCE</span>
        @if (errorMsg()) {
          <h2 style="font-size: 28px; margin-bottom: 10px; color: var(--gf-red);">NO SE PUDO COMPLETAR EL ACCESO</h2>
          <p style="font-size: 13px; color: var(--gf-muted); margin-bottom: 20px;">{{ errorMsg() }}</p>
          <a routerLink="/auth" class="gf-btn gf-btn-red">Volver a Iniciar Sesión</a>
        } @else {
          <h2 style="font-size: 28px; margin-bottom: 10px;">VERIFICANDO IDENTIDAD...</h2>
          <p style="font-size: 13px; color: var(--gf-muted);">
            Intercambiando código PKCE con Cognito y sincronizando tu rol autoritativo desde MS-01 Auth.
          </p>
        }
      </div>
    </div>
  `
})
export class CallbackComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private auth = inject(AuthService);

  errorMsg = signal('');

  ngOnInit(): void {
    const params = this.route.snapshot.queryParamMap;
    const oauthError = params.get('error');
    if (oauthError) {
      this.errorMsg.set(params.get('error_description') || oauthError);
      return;
    }

    const code = params.get('code');
    const state = params.get('state');
    if (!code) {
      this.errorMsg.set('La respuesta de Cognito no incluye el código de autorización.');
      return;
    }

    this.auth.handleCognitoCallback(code, state).subscribe({
      next: (session) => {
        const role = session.role?.toUpperCase();
        if (role === 'ADMIN' || role === 'JEFE') {
          void this.router.navigate(['/admin']);
        } else {
          void this.router.navigate(['/tienda']);
        }
      },
      error: (err) => {
        this.errorMsg.set(
          err?.error?.message ||
            err?.message ||
            'Error al intercambiar el código PKCE o sincronizar perfil en MS-01.'
        );
      }
    });
  }
}
