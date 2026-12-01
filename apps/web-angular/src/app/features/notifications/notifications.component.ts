import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NotificationService } from '../../core/services/notification.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationRecord } from '../../core/models/gymfood.models';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [DatePipe],
  template: `
    <div class="gf-container" style="padding: 36px 20px;">
      <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 16px; margin-bottom: 24px;">
        <div>
          <span class="gf-badge gf-badge-green" style="margin-bottom: 6px;">CONEXIÓN REAL · GET :8088/API/NOTIFICATIONS</span>
          <h1 style="font-size: 38px; line-height: 1;">CENTRO DE NOTIFICACIONES Y AUDITORÍA N8N</h1>
        </div>
        <div style="display: flex; gap: 10px;">
          <button (click)="dispararPrueba()" [disabled]="sending()" class="gf-btn gf-btn-red">
            {{ sending() ? 'Enviando a n8n...' : '+ Disparar Alerta de Prueba' }}
          </button>
          <button (click)="cargarHistorial()" class="gf-btn gf-btn-outline">Actualizar Lista</button>
        </div>
      </div>

      @if (records().length === 0) {
        <div style="background: #fff; border: 1px solid var(--gf-border); padding: 40px; text-align: center; border-radius: 6px;">
          <h3 style="font-size: 24px; margin-bottom: 8px;">AÚN NO HAY NOTIFICACIONES EN MEMORIA</h3>
          <p style="font-size: 13px; color: var(--gf-muted); margin-bottom: 16px;">
            Registra un usuario nuevo en "Ingresar / Registro" o presiona "+ Disparar Alerta de Prueba" para ver la integración en vivo con n8n.
          </p>
        </div>
      } @else {
        <div style="display: flex; flex-direction: column; gap: 12px;">
          @for (item of records(); track item.timestamp) {
            <div style="background: #fff; border: 1px solid var(--gf-border); border-left: 5px solid var(--gf-red); padding: 18px 22px; border-radius: 6px; display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap;">
              <div>
                <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 6px;">
                  <span class="gf-badge" style="background: var(--gf-black); color: #fff;">{{ item.event }}</span>
                  <span style="font-weight: 700; font-size: 14px;">{{ item.fullName }}</span>
                  <span style="font-size: 12px; color: var(--gf-muted);">({{ item.email }} · {{ item.role }})</span>
                </div>
                <p style="font-size: 14px; color: var(--gf-text);">{{ item.message }}</p>
              </div>

              <div style="text-align: right;">
                <span class="gf-badge"
                  [class.gf-badge-green]="item.status === 'ENVIADO_A_N8N'"
                  [class.gf-badge-yellow]="item.status !== 'ENVIADO_A_N8N'">
                  {{ item.status }}
                </span>
                <div style="font-size: 11px; color: var(--gf-muted); margin-top: 6px;">
                  {{ item.timestamp | date:'dd/MM/yyyy HH:mm:ss' }}
                </div>
              </div>
            </div>
          }
        </div>
      }
    </div>
  `
})
export class NotificationsComponent implements OnInit {
  private notifService = inject(NotificationService);
  private auth = inject(AuthService);

  records = signal<NotificationRecord[]>([]);
  sending = signal(false);

  ngOnInit(): void {
    this.cargarHistorial();
  }

  cargarHistorial(): void {
    this.notifService.getHistory().subscribe({
      next: (data) => this.records.set(data),
      error: () => this.records.set([])
    });
  }

  dispararPrueba(): void {
    this.sending.set(true);
    const user = this.auth.currentUser();
    const name = user?.fullName || 'Atleta GymFood Demo';
    const mail = user?.email || 'demo@gymfood.com';
    const role = user?.role || 'CLIENTE';

    this.notifService.sendTestWelcome(name, mail, role).subscribe({
      next: () => {
        this.sending.set(false);
        this.cargarHistorial();
      },
      error: () => this.sending.set(false)
    });
  }
}