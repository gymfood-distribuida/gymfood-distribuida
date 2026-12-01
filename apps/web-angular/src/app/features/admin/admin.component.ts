import { Component } from '@angular/core';

@Component({
  selector: 'app-admin',
  standalone: true,
  template: `
    <div class="gf-container" style="padding: 36px 20px;">
      <div style="margin-bottom: 24px;">
        <span class="gf-badge gf-badge-yellow" style="margin-bottom: 6px;">PANEL EJECUTIVO DEL ADMINISTRADOR (MOCK VISUAL)</span>
        <h1 style="font-size: 40px; line-height: 1;">RESUMEN OPERATIVO — GYMFOOD QUITO</h1>
      </div>

      <div style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 28px;">
        <div style="background: #fff; border: 1px solid var(--gf-border); padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: var(--gf-muted);">VENTAS DEL MES</div>
          <div style="font-size: 32px; font-weight: 800; margin: 4px 0;">$4,820.00</div>
          <span class="gf-badge gf-badge-green">+18% VS MES ANTERIOR</span>
        </div>
        <div style="background: #fff; border: 1px solid var(--gf-border); padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: var(--gf-muted);">ALERTAS DE STOCK BAJO</div>
          <div style="font-size: 32px; font-weight: 800; color: var(--gf-red); margin: 4px 0;">4 SKUs</div>
          <span class="gf-badge gf-badge-red">REPOSICIÓN URGENTE</span>
        </div>
        <div style="background: #fff; border: 1px solid var(--gf-border); padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: var(--gf-muted);">PREVENTAS ACTIVAS</div>
          <div style="font-size: 32px; font-weight: 800; margin: 4px 0;">18 Reservas</div>
          <span class="gf-badge gf-badge-yellow">LOTE USA EN TRÁNSITO</span>
        </div>
        <div style="background: var(--gf-black); color: #fff; padding: 20px; border-radius: 6px;">
          <div style="font-size: 11px; font-weight: 700; color: #a1a1aa;">WEBHOOKS N8N</div>
          <div style="font-size: 32px; font-weight: 800; color: var(--gf-yellow); margin: 4px 0;">100% OK</div>
          <span class="gf-badge gf-badge-green">MS-08 CONECTADO</span>
        </div>
      </div>

      <div style="background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; overflow: hidden;">
        <div style="padding: 16px 20px; border-bottom: 1px solid var(--gf-border); font-weight: 800; text-transform: uppercase; font-size: 14px;">
          Control Rápido de Inventario y Lotes (Datos Simulados)
        </div>
        <table style="width: 100%; border-collapse: collapse; font-size: 13px; text-align: left;">
          <thead style="background: var(--gf-bg); text-transform: uppercase; font-size: 11px;">
            <tr>
              <th style="padding: 12px 20px;">SKU</th>
              <th style="padding: 12px 20px;">Suplemento</th>
              <th style="padding: 12px 20px;">Categoría</th>
              <th style="padding: 12px 20px;">Stock</th>
              <th style="padding: 12px 20px;">Estado</th>
            </tr>
          </thead>
          <tbody>
            <tr style="border-top: 1px solid var(--gf-border);">
              <td style="padding: 12px 20px; font-weight: 700;">GF-ON-001</td>
              <td style="padding: 12px 20px;">Gold Standard 100% Whey 5 lbs</td>
              <td style="padding: 12px 20px;">Proteínas</td>
              <td style="padding: 12px 20px; font-weight: 700;">14 uds</td>
              <td style="padding: 12px 20px;"><span class="gf-badge gf-badge-green">EN STOCK</span></td>
            </tr>
            <tr style="border-top: 1px solid var(--gf-border);">
              <td style="padding: 12px 20px; font-weight: 700;">GF-KL-014</td>
              <td style="padding: 12px 20px;">Shaaboom Pump 385g</td>
              <td style="padding: 12px 20px;">Pre-Entrenos</td>
              <td style="padding: 12px 20px; font-weight: 700;">0 uds (12 prev.)</td>
              <td style="padding: 12px 20px;"><span class="gf-badge gf-badge-yellow">PREVENTA</span></td>
            </tr>
            <tr style="border-top: 1px solid var(--gf-border);">
              <td style="padding: 12px 20px; font-weight: 700;">GF-IL-008</td>
              <td style="padding: 12px 20px;">Psychotic Pre-Workout 35 serv</td>
              <td style="padding: 12px 20px;">Pre-Entrenos</td>
              <td style="padding: 12px 20px; font-weight: 700; color: var(--gf-red);">2 uds</td>
              <td style="padding: 12px 20px;"><span class="gf-badge gf-badge-red">STOCK CRÍTICO</span></td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  `
})
export class AdminComponent {}