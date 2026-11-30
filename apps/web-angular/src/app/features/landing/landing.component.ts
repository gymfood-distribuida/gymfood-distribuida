import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section style="background: var(--gf-black); color: var(--gf-white); padding: 72px 0; border-bottom: 4px solid var(--gf-red);">
      <div class="gf-container" style="display: grid; grid-template-columns: 1.3fr 1fr; gap: 40px; align-items: center;">
        <div>
          <span class="gf-badge gf-badge-yellow" style="margin-bottom: 16px;">ARQUITECTURA DISTRIBUIDA · MS-01 + MS-08 + N8N</span>
          <h1 style="font-size: 58px; line-height: 0.98; font-weight: 800; margin-bottom: 18px;">
            POTENCIA REAL <span style="color: var(--gf-red);">SIN RELLENOS</span> EN QUITO Y TODO ECUADOR
          </h1>
          <p style="color: #d4d4d8; font-size: 16px; max-width: 560px; margin-bottom: 28px;">
            Suplementos 100% originales con control de stock en tiempo real, reserva de preventas USA y alertas automáticas desde el registro de tu cuenta.
          </p>
          <div style="display: flex; gap: 12px; flex-wrap: wrap;">
            <a routerLink="/auth" class="gf-btn gf-btn-red">Crear Cuenta / Iniciar Sesión</a>
            <a routerLink="/tienda" class="gf-btn gf-btn-outline" style="background: transparent; color: #fff; border-color: #fff;">Explorar Catálogo</a>
          </div>
        </div>

        <div style="background: var(--gf-dark); border: 1px solid #27272a; padding: 28px; border-radius: 6px;">
          <div style="font-size: 11px; color: var(--gf-yellow); font-weight: 700; margin-bottom: 8px;">FLUJO DISTRIBUIDO EN VIVO</div>
          <h3 style="font-size: 26px; margin-bottom: 14px;">¿QUÉ ESTÁ CONECTADO EN ESTA DEMO?</h3>
          <ul style="list-style: none; display: flex; flex-direction: column; gap: 12px; font-size: 13px; color: #e4e4e7;">
            <li>✅ <strong>MS-01 Auth (:8081):</strong> Registro y Login reales persistidos en PostgreSQL con JWT.</li>
            <li>✅ <strong>MS-08 Notificaciones (:8088):</strong> Recepción de evento <code>USER_REGISTERED</code> y envío a Webhook.</li>
            <li>✅ <strong>Orquestador n8n (:5678):</strong> Procesamiento asíncrono confirmado con estado <code>ENVIADO_A_N8N</code>.</li>
            <li>🎨 <strong>Tienda & Panel Jefe:</strong> Vistas visuales mockeadas con el branding oficial de @gymfood.ec.</li>
          </ul>
        </div>
      </div>
    </section>

    <section class="gf-container" style="padding: 48px 20px; display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px;">
      <div style="background: #fff; border: 1px solid var(--gf-border); padding: 24px; border-radius: 6px;">
        <span class="gf-badge gf-badge-green" style="margin-bottom: 10px;">01 · IDENTIDAD</span>
        <h3 style="font-size: 24px; margin-bottom: 6px;">REGISTRO CON ACTIVACIÓN</h3>
        <p style="font-size: 13px; color: var(--gf-muted);">Al registrarte en el módulo de autenticación, se genera tu token JWT y se emite el evento de bienvenida.</p>
      </div>
      <div style="background: #fff; border: 1px solid var(--gf-border); padding: 24px; border-radius: 6px;">
        <span class="gf-badge gf-badge-yellow" style="margin-bottom: 10px;">02 · DESACOPLAMIENTO</span>
        <h3 style="font-size: 24px; margin-bottom: 6px;">COMUNICACIÓN ENTRE SERVICIOS</h3>
        <p style="font-size: 13px; color: var(--gf-muted);">MS-01 delega la notificación a MS-08 sin acoplar bases de datos ni bloquear la experiencia del cliente.</p>
      </div>
      <div style="background: #fff; border: 1px solid var(--gf-border); padding: 24px; border-radius: 6px;">
        <span class="gf-badge gf-badge-red" style="margin-bottom: 10px;">03 · AUDITORÍA</span>
        <h3 style="font-size: 24px; margin-bottom: 6px;">TRAZABILIDAD EN TIEMPO REAL</h3>
        <p style="font-size: 13px; color: var(--gf-muted);">Consulta desde el Centro de Notificaciones cada evento procesado hacia el webhook de n8n.</p>
      </div>
    </section>
  `
})
export class LandingComponent {}