import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AdminService } from '../../core/services/admin.service';
import { AuthService } from '../../core/services/auth.service';
import { AdminUserSummary, InvitationSummary } from '../../core/models/gymfood.models';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [FormsModule, DatePipe],
  template: `
    <div class="gf-container" style="padding: 36px 20px;">
      <div style="display: flex; justify-content: space-between; align-items: flex-end; flex-wrap: wrap; gap: 16px; margin-bottom: 24px;">
        <div>
          <span class="gf-badge gf-badge-yellow" style="margin-bottom: 6px;">
            PANEL DE IDENTIDAD Y GOBIERNO · ROL {{ currentRole() }}
          </span>
          <h1 style="font-size: 40px; line-height: 1;">ADMINISTRACIÓN DE ACCESOS — GYMFOOD</h1>
        </div>
        <button (click)="refreshAll()" [disabled]="loading()" class="gf-btn gf-btn-outline">
          {{ loading() ? 'Sincronizando...' : 'Actualizar Datos' }}
        </button>
      </div>

      @if (feedbackMsg()) {
        <div style="background: #dcfce7; color: #166534; padding: 12px 16px; border-radius: 4px; font-size: 13px; margin-bottom: 16px; font-weight: 600;">
          {{ feedbackMsg() }}
        </div>
      }
      @if (errorMsg()) {
        <div style="background: #fee2e2; color: #991b1b; padding: 12px 16px; border-radius: 4px; font-size: 13px; margin-bottom: 16px; font-weight: 600;">
          {{ errorMsg() }}
        </div>
      }

      <!-- KPIs en vivo -->
      <div style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 28px;">
        <div style="background: #fff; border: 1px solid var(--gf-border); padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: var(--gf-muted);">USUARIOS TOTALES</div>
          <div style="font-size: 32px; font-weight: 800; margin: 4px 0;">{{ users().length }}</div>
          <span class="gf-badge gf-badge-green">POSTGRESQL</span>
        </div>
        <div style="background: #fff; border: 1px solid var(--gf-border); padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: var(--gf-muted);">INVITACIONES SAGA</div>
          <div style="font-size: 32px; font-weight: 800; margin: 4px 0;">{{ invitations().length }}</div>
          <span class="gf-badge gf-badge-yellow">MS-01 + MS-08</span>
        </div>
        <div style="background: #fff; border: 1px solid var(--gf-border); padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: var(--gf-muted);">COMPENSACIÓN PENDIENTE</div>
          <div style="font-size: 32px; font-weight: 800; color: var(--gf-red); margin: 4px 0;">{{ compensationCount() }}</div>
          <span class="gf-badge gf-badge-red">COMPENSATION_REQUIRED</span>
        </div>
        <div style="background: var(--gf-black); color: #fff; padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: #a1a1aa;">SESIÓN ACTUAL</div>
          <div style="font-size: 26px; font-weight: 800; color: var(--gf-yellow); margin: 4px 0;">{{ currentRole() }}</div>
          <span class="gf-badge gf-badge-green">RBAC ACTIVO</span>
        </div>
      </div>

      <!-- Formulario de Creación de Invitaciones -->
      <div style="background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; padding: 22px; margin-bottom: 24px;">
        <h2 style="font-size: 20px; margin-bottom: 6px;">INVITAR NUEVO MIEMBRO INTERNO</h2>
        <p style="font-size: 13px; color: var(--gf-muted); margin-bottom: 16px;">
          @if (isAdmin()) {
            Como <strong>ADMIN</strong> puedes invitar cuentas con rol <strong>JEFE</strong> o <strong>EMPLEADO</strong>.
          } @else {
            Como <strong>JEFE</strong> puedes invitar cuentas operativas con rol <strong>EMPLEADO</strong>.
          }
        </p>

        <form (ngSubmit)="onCreateInvitation()" style="display: flex; gap: 12px; flex-wrap: wrap; align-items: flex-end;">
          <div style="flex: 2; min-width: 240px;">
            <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Correo del Invitado</label>
            <input [(ngModel)]="inviteEmail" name="inviteEmail" type="email" required placeholder="colaborador@gymfood.com"
              style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px;">
          </div>
          <div style="flex: 1; min-width: 180px;">
            <label style="font-size: 11px; font-weight: 700; text-transform: uppercase;">Rol Asignado</label>
            <select [(ngModel)]="inviteRole" name="inviteRole"
              style="width: 100%; padding: 10px 12px; border: 1px solid var(--gf-border); border-radius: 4px; margin-top: 4px; background: #fff;">
              <option value="EMPLEADO">EMPLEADO</option>
              @if (isAdmin()) {
                <option value="JEFE">JEFE</option>
              }
            </select>
          </div>
          <button type="submit" [disabled]="submittingInvite()" class="gf-btn gf-btn-red" style="padding: 11px 20px;">
            {{ submittingInvite() ? 'Enviando invitación...' : 'Enviar Invitación →' }}
          </button>
        </form>
      </div>

      <!-- Tabla de Invitaciones Saga -->
      <div style="background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; overflow: hidden; margin-bottom: 24px;">
        <div style="padding: 16px 20px; border-bottom: 1px solid var(--gf-border); font-weight: 800; text-transform: uppercase; font-size: 14px;">
          Invitaciones y Estado Saga (MS-01)
        </div>
        <div style="overflow-x: auto;">
          <table style="width: 100%; border-collapse: collapse; font-size: 13px; text-align: left;">
            <thead style="background: var(--gf-bg); text-transform: uppercase; font-size: 11px;">
              <tr>
                <th style="padding: 12px 16px;">ID</th>
                <th style="padding: 12px 16px;">Correo</th>
                <th style="padding: 12px 16px;">Rol</th>
                <th style="padding: 12px 16px;">Estado Saga</th>
                <th style="padding: 12px 16px;">Intentos</th>
                <th style="padding: 12px 16px;">Invitado por</th>
                <th style="padding: 12px 16px;">Expira</th>
                <th style="padding: 12px 16px;">Acciones</th>
              </tr>
            </thead>
            <tbody>
              @if (invitations().length === 0) {
                <tr>
                  <td colspan="8" style="padding: 20px; text-align: center; color: var(--gf-muted);">
                    No hay invitaciones registradas todavía.
                  </td>
                </tr>
              }
              @for (inv of invitations(); track inv.id) {
                <tr style="border-top: 1px solid var(--gf-border);">
                  <td style="padding: 12px 16px; font-weight: 700;">#{{ inv.id }}</td>
                  <td style="padding: 12px 16px;">
                    <div style="font-weight: 600;">{{ inv.email }}</div>
                    @if (inv.lastError) {
                      <div style="font-size: 11px; color: var(--gf-red);">{{ inv.lastError }}</div>
                    }
                  </td>
                  <td style="padding: 12px 16px;"><span class="gf-badge">{{ inv.role }}</span></td>
                  <td style="padding: 12px 16px;">
                    <span class="gf-badge"
                      [class.gf-badge-green]="inv.sagaState === 'COMPLETED'"
                      [class.gf-badge-yellow]="inv.sagaState === 'PENDING' || inv.sagaState === 'PROCESSING'"
                      [class.gf-badge-red]="inv.sagaState === 'COMPENSATION_REQUIRED' || inv.sagaState === 'FAILED'">
                      {{ inv.sagaState }}
                    </span>
                  </td>
                  <td style="padding: 12px 16px;">{{ inv.attemptCount }}</td>
                  <td style="padding: 12px 16px; font-size: 12px; color: var(--gf-muted);">{{ inv.invitedBy }}</td>
                  <td style="padding: 12px 16px; font-size: 12px; color: var(--gf-muted);">
                    {{ inv.expiresAt | date:'dd/MM/yyyy HH:mm' }}
                  </td>
                  <td style="padding: 12px 16px;">
                    <div style="display: flex; gap: 8px; flex-wrap: wrap;">
                      @if (canRevoke(inv)) {
                        <button (click)="onRevokeInvitation(inv)" class="gf-btn gf-btn-outline" style="padding: 6px 10px; font-size: 11px;">
                          Revocar
                        </button>
                      }
                      @if (isAdmin() && inv.sagaState === 'COMPENSATION_REQUIRED') {
                        <button (click)="onCompensateInvitation(inv)" class="gf-btn gf-btn-red" style="padding: 6px 10px; font-size: 11px;">
                          Compensar
                        </button>
                      }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>

      <!-- Tabla de Usuarios -->
      <div style="background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; overflow: hidden;">
        <div style="padding: 16px 20px; border-bottom: 1px solid var(--gf-border); font-weight: 800; text-transform: uppercase; font-size: 14px;">
          Usuarios Activos e Inactivos (PostgreSQL + Cognito)
        </div>
        <div style="overflow-x: auto;">
          <table style="width: 100%; border-collapse: collapse; font-size: 13px; text-align: left;">
            <thead style="background: var(--gf-bg); text-transform: uppercase; font-size: 11px;">
              <tr>
                <th style="padding: 12px 16px;">ID</th>
                <th style="padding: 12px 16px;">Nombre</th>
                <th style="padding: 12px 16px;">Correo</th>
                <th style="padding: 12px 16px;">Rol</th>
                <th style="padding: 12px 16px;">Estado</th>
                <th style="padding: 12px 16px;">Token Version</th>
                <th style="padding: 12px 16px;">Acciones</th>
              </tr>
            </thead>
            <tbody>
              @if (users().length === 0) {
                <tr>
                  <td colspan="7" style="padding: 20px; text-align: center; color: var(--gf-muted);">
                    No se encontraron usuarios registrados.
                  </td>
                </tr>
              }
              @for (u of users(); track u.id) {
                <tr style="border-top: 1px solid var(--gf-border);">
                  <td style="padding: 12px 16px; font-weight: 700;">#{{ u.id }}</td>
                  <td style="padding: 12px 16px; font-weight: 600;">{{ u.fullName }}</td>
                  <td style="padding: 12px 16px;">{{ u.email }}</td>
                  <td style="padding: 12px 16px;"><span class="gf-badge">{{ u.role }}</span></td>
                  <td style="padding: 12px 16px;">
                    <span class="gf-badge"
                      [class.gf-badge-green]="u.status === 'ACTIVE'"
                      [class.gf-badge-red]="u.status !== 'ACTIVE'">
                      {{ u.status }}
                    </span>
                  </td>
                  <td style="padding: 12px 16px;">v{{ u.tokenVersion }}</td>
                  <td style="padding: 12px 16px;">
                    @if (canDeactivate(u)) {
                      <button (click)="onDeactivateUser(u)" class="gf-btn gf-btn-outline" style="padding: 6px 10px; font-size: 11px; color: var(--gf-red); border-color: var(--gf-red);">
                        Desactivar
                      </button>
                    } @else {
                      <span style="font-size: 11px; color: var(--gf-muted);">—</span>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `
})
export class AdminComponent implements OnInit {
  private adminService = inject(AdminService);
  private auth = inject(AuthService);

  invitations = signal<InvitationSummary[]>([]);
  users = signal<AdminUserSummary[]>([]);
  loading = signal(false);
  submittingInvite = signal(false);
  feedbackMsg = signal('');
  errorMsg = signal('');

  inviteEmail = '';
  inviteRole: 'JEFE' | 'EMPLEADO' = 'EMPLEADO';

  currentRole = computed(() => (this.auth.currentUser()?.role || 'CLIENTE').toUpperCase());
  isAdmin = computed(() => this.currentRole() === 'ADMIN');
  compensationCount = computed(
    () => this.invitations().filter((i) => i.sagaState === 'COMPENSATION_REQUIRED').length
  );

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    this.loading.set(true);
    this.errorMsg.set('');

    this.adminService.listInvitations().subscribe({
      next: (data) => {
        this.invitations.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMsg.set(err?.error?.message || 'Error al cargar invitaciones desde MS-01.');
      }
    });

    this.adminService.listUsers().subscribe({
      next: (data) => this.users.set(data),
      error: (err) => {
        this.errorMsg.set(err?.error?.message || 'Error al cargar usuarios desde MS-01.');
      }
    });
  }

  onCreateInvitation(): void {
    const email = this.inviteEmail.trim();
    if (!email) {
      return;
    }
    const role: 'JEFE' | 'EMPLEADO' = this.isAdmin() ? this.inviteRole : 'EMPLEADO';

    this.submittingInvite.set(true);
    this.feedbackMsg.set('');
    this.errorMsg.set('');

    this.adminService.createInvitation({ email, role }).subscribe({
      next: (created) => {
        this.submittingInvite.set(false);
        this.inviteEmail = '';
        this.feedbackMsg.set(
          `Invitación #${created.id} creada para ${created.email} (${created.role}) y despachada vía MS-08.`
        );
        this.refreshAll();
      },
      error: (err) => {
        this.submittingInvite.set(false);
        this.errorMsg.set(err?.error?.message || 'No se pudo crear la invitación.');
      }
    });
  }

  canRevoke(inv: InvitationSummary): boolean {
    return (
      inv.sagaState === 'PENDING' ||
      inv.sagaState === 'PROCESSING' ||
      inv.sagaState === 'COMPENSATION_REQUIRED'
    );
  }

  onRevokeInvitation(inv: InvitationSummary): void {
    this.feedbackMsg.set('');
    this.errorMsg.set('');
    this.adminService.revokeInvitation(inv.id).subscribe({
      next: (updated) => {
        this.feedbackMsg.set(`Invitación #${updated.id} revocada (${updated.sagaState}).`);
        this.refreshAll();
      },
      error: (err) => {
        this.errorMsg.set(err?.error?.message || 'No se pudo revocar la invitación.');
      }
    });
  }

  onCompensateInvitation(inv: InvitationSummary): void {
    this.feedbackMsg.set('');
    this.errorMsg.set('');
    this.adminService.compensateInvitation(inv.id).subscribe({
      next: (updated) => {
        this.feedbackMsg.set(`Compensación ejecutada para invitación #${updated.id} (${updated.sagaState}).`);
        this.refreshAll();
      },
      error: (err) => {
        this.errorMsg.set(err?.error?.message || 'No se pudo compensar la invitación.');
      }
    });
  }

  canDeactivate(user: AdminUserSummary): boolean {
    if (user.status !== 'ACTIVE') {
      return false;
    }
    const targetRole = user.role?.toUpperCase();
    if (targetRole === 'ADMIN') {
      return false;
    }
    if (!this.isAdmin() && targetRole === 'JEFE') {
      return false;
    }
    return true;
  }

  onDeactivateUser(user: AdminUserSummary): void {
    this.feedbackMsg.set('');
    this.errorMsg.set('');
    this.adminService.deactivateUser(user.email).subscribe({
      next: (updated) => {
        this.feedbackMsg.set(
          `Usuario ${updated.email} desactivado (tokenVersion v${updated.tokenVersion}).`
        );
        this.refreshAll();
      },
      error: (err) => {
        this.errorMsg.set(err?.error?.message || 'No se pudo desactivar el usuario.');
      }
    });
  }
}
