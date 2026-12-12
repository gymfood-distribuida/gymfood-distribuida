import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <div style="background: var(--gf-black); color: #fff; font-size: 11px; padding: 6px 0; text-align: center; letter-spacing: 0.04em;">
      DESDE 2018 · LOCAL EN QUITO (HERNÁN CORTÉS N58-203) · ENVÍOS A TODO ECUADOR · TODAS LAS FORMAS DE PAGO
    </div>

    <header style="background: var(--gf-white); border-bottom: 1px solid var(--gf-border); position: sticky; top: 0; z-index: 50;">
      <div class="gf-container" style="height: 68px; display: flex; align-items: center; justify-content: space-between; gap: 16px;">
        <a routerLink="/bienvenida" style="text-decoration: none; display: flex; flex-direction: column;">
          <span class="gf-heading" style="font-size: 28px; font-weight: 800; line-height: 1; color: var(--gf-black);">
            GYM<span style="color: var(--gf-red);">FOOD</span>
          </span>
          <span style="font-size: 9px; font-weight: 700; letter-spacing: 0.14em; color: var(--gf-muted);">
            SUPLEMENTOS Y VITAMINAS
          </span>
        </a>

        <nav style="display: flex; align-items: center; gap: 20px; font-size: 13px; font-weight: 700;">
          <a routerLink="/bienvenida" routerLinkActive="active-link" class="nav-item">Inicio</a>
          <a routerLink="/tienda" routerLinkActive="active-link" class="nav-item">Catálogo (Mock)</a>
          <a routerLink="/notificaciones" routerLinkActive="active-link" class="nav-item">
            Notificaciones MS-08
            <span class="gf-badge gf-badge-red" style="margin-left: 4px;">LIVE</span>
          </a>
          @if (auth.hasAnyRole(['ADMIN', 'JEFE'])) {
            <a routerLink="/admin" routerLinkActive="active-link" class="nav-item">Panel Admin / Jefe</a>
          }
        </nav>

        <div style="display: flex; align-items: center; gap: 10px;">
          @if (auth.currentUser(); as user) {
            <div style="text-align: right; font-size: 12px;">
              <div style="font-weight: 700;">{{ user.fullName }}</div>
              <div style="font-size: 10px; color: var(--gf-green); font-weight: 700;">{{ user.role }} · ACTIVO</div>
            </div>
            <button (click)="salir()" class="gf-btn gf-btn-outline" style="padding: 8px 14px;">Salir</button>
          } @else {
            <a routerLink="/auth" class="gf-btn gf-btn-red">Ingresar / Registro</a>
          }
        </div>
      </div>
    </header>
  `,
  styles: [`
    .nav-item {
      text-decoration: none;
      color: var(--gf-black);
      text-transform: uppercase;
      padding: 6px 0;
      border-bottom: 2px solid transparent;
    }
    .active-link {
      color: var(--gf-red);
      border-bottom-color: var(--gf-red);
    }
  `]
})
export class NavbarComponent {
  auth = inject(AuthService);
  private router = inject(Router);

  salir(): void {
    const redirectCognito = this.auth.useCognito;
    this.auth.logout(redirectCognito);
    if (!redirectCognito) {
      void this.router.navigate(['/bienvenida']);
    }
  }
}
