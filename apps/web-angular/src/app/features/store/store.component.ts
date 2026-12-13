import { Component, signal } from '@angular/core';
import { ProductMock } from '../../core/models/gymfood.models';

@Component({
  selector: 'app-store',
  standalone: true,
  template: `
    <div class="gf-container" style="padding: 36px 20px;">
      <div style="display: flex; justify-content: space-between; align-items: end; margin-bottom: 24px; flex-wrap: wrap; gap: 12px;">
        <div>
          <span class="gf-badge gf-badge-yellow" style="margin-bottom: 6px;">VISTA DEMOSTRATIVA (DATOS MOCKEADOS)</span>
          <h1 style="font-size: 40px; line-height: 1;">CATÁLOGO OFICIAL GYMFOOD QUITO</h1>
        </div>
        <div style="display: flex; gap: 8px;">
          @for (cat of categories; track cat) {
            <button (click)="selectedCat.set(cat)"
              [class]="selectedCat() === cat ? 'gf-btn gf-btn-dark' : 'gf-btn gf-btn-outline'"
              style="padding: 8px 14px; font-size: 12px;">
              {{ cat }}
            </button>
          }
        </div>
      </div>

      <div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 20px;">
        @for (p of filteredProducts(); track p.id) {
          <div style="background: #fff; border: 1px solid var(--gf-border); border-radius: 6px; padding: 18px; display: flex; flex-direction: column; justify-content: space-between;">
            <div>
              <div style="display: flex; justify-content: space-between; margin-bottom: 12px;">
                <span class="gf-badge" [class.gf-badge-green]="p.stockStatus === 'EN_STOCK'" [class.gf-badge-yellow]="p.stockStatus === 'PREVENTA'">
                  {{ p.stockLabel }}
                </span>
                <span style="font-size: 11px; color: var(--gf-muted); font-weight: 700;">{{ p.category }}</span>
              </div>

              <img
                [src]="p.imageUrl"
                [alt]="p.imageAlt"
                (error)="usarImagenRespaldo($event)"
                style="width: 100%; height: 180px; object-fit: cover; border-radius: 8px; margin-bottom: 14px; display: block;"
              />

              <div style="font-size: 11px; color: var(--gf-muted); font-weight: 700;">{{ p.brand }}</div>
              <h3 style="font-size: 22px; margin: 2px 0 6px;">{{ p.name }}</h3>
              <p style="font-size: 12px; color: var(--gf-muted); margin-bottom: 16px;">{{ p.specs }}</p>
            </div>

            <div style="display: flex; justify-content: space-between; align-items: center; border-top: 1px solid var(--gf-border); padding-top: 12px;">
              <span style="font-size: 22px; font-weight: 800;">\${{ p.price.toFixed(2) }}</span>
              <button (click)="avisarMock(p.name)" [class]="p.stockStatus === 'EN_STOCK' ? 'gf-btn gf-btn-red' : 'gf-btn gf-btn-dark'" style="padding: 8px 14px; font-size: 12px;">
                {{ p.stockStatus === 'EN_STOCK' ? 'Añadir' : 'Preventa' }}
              </button>
            </div>
          </div>
        }
      </div>
    </div>
  `
})
export class StoreComponent {
  categories = ['TODOS', 'PROTEÍNAS', 'CREATINAS', 'PRE-ENTRENOS', 'VITAMINAS'];
  selectedCat = signal('TODOS');

  private readonly imagenRespaldo =
    'data:image/svg+xml,' +
    encodeURIComponent(
      '<svg xmlns="http://www.w3.org/2000/svg" width="800" height="180" viewBox="0 0 800 180">' +
        '<rect width="800" height="180" rx="8" fill="#f4f4f5"/>' +
        '<text x="400" y="96" text-anchor="middle" fill="#71717a" font-family="Arial,sans-serif" font-size="18">Imagen no disponible</text>' +
      '</svg>'
    );

  products: ProductMock[] = [
    { id: '1', brand: 'OPTIMUM NUTRITION', name: 'GOLD STANDARD 100% WHEY 5 LBS', specs: '24g Proteína · 5.5g BCAA · 74 Servicios', category: 'PROTEÍNAS', price: 78.00, stockStatus: 'EN_STOCK', stockLabel: 'EN STOCK · 14 UDS', imageBg: '#18181b', imageUrl: 'https://images.unsplash.com/photo-1579722821273-0f6c7d44362f?auto=format&fit=crop&w=800&q=80', imageAlt: 'Batido de proteína whey junto a una bolsa de suplemento' },
    { id: '2', brand: 'INSANE LABZ', name: 'PSYCHOTIC PRE-WORKOUT 35 SERV', specs: 'Alta Potencia · Fruit Punch · 220g', category: 'PRE-ENTRENOS', price: 38.00, stockStatus: 'EN_STOCK', stockLabel: 'EN STOCK · 8 UDS', imageBg: '#991b1b', imageUrl: 'https://images.unsplash.com/photo-1517836357463-d25dfeac3438?auto=format&fit=crop&w=800&q=80', imageAlt: 'Pre-entreno: levantamiento de barra olímpica en el gimnasio' },
    { id: '3', brand: 'NUTREX RESEARCH', name: 'CREATINE MONOHYDRATE 300G', specs: '100% Pura Micronizada · 60 Servicios', category: 'CREATINAS', price: 32.00, stockStatus: 'EN_STOCK', stockLabel: 'EN STOCK · 22 UDS', imageBg: '#27272a', imageUrl: 'https://images.unsplash.com/photo-1593095948071-474c5cc2989d?auto=format&fit=crop&w=800&q=80', imageAlt: 'Creatina monohidratada en polvo con cuchara medidora' },
    { id: '4', brand: 'KEVIN LEVRONE', name: 'SHAABOOM PUMP 385G', specs: 'Pre-Entreno sin creatina · 44 Servicios', category: 'PRE-ENTRENOS', price: 42.00, stockStatus: 'PREVENTA', stockLabel: 'PREVENTA · LLEGA EN 4 DÍAS', imageBg: '#b45309', imageUrl: 'https://images.unsplash.com/photo-1534438327276-14e5300c3a48?auto=format&fit=crop&w=800&q=80', imageAlt: 'Pre-entreno en un gimnasio con rack de mancuernas' },
    { id: '5', brand: 'DYMATIZE', name: 'ISO 100 HYDROLYZED 5 LBS', specs: '25g Aislada · 0g Azúcar · Gourmet Vanilla', category: 'PROTEÍNAS', price: 95.00, stockStatus: 'EN_STOCK', stockLabel: 'EN STOCK · 5 UDS', imageBg: '#1e3a8a', imageUrl: 'https://images.unsplash.com/photo-1579722820308-d74e571900a9?auto=format&fit=crop&w=800&q=80', imageAlt: 'Preparación de un batido de proteína whey hidrolizada' },
    { id: '6', brand: 'MUSCLETECH', name: 'PLATINUM 100% OMEGA 3', specs: '100 Softgels · Salud Cardiovascular', category: 'VITAMINAS', price: 19.50, stockStatus: 'EN_STOCK', stockLabel: 'EN STOCK · 19 UDS', imageBg: '#065f46', imageUrl: 'https://images.unsplash.com/photo-1471864190281-a93a3070b6de?auto=format&fit=crop&w=800&q=80', imageAlt: 'Cápsulas de vitaminas y aminoácidos' }
  ];

  filteredProducts(): ProductMock[] {
    if (this.selectedCat() === 'TODOS') return this.products;
    return this.products.filter((p) => p.category === this.selectedCat());
  }

  avisarMock(nombre: string): void {
    alert(`Vista mockeada: "${nombre}" seleccionado. En esta entrega los microservicios activos son MS-01 (Auth) y MS-08 (Notificaciones).`);
  }

  usarImagenRespaldo(event: Event): void {
    const img = event.target as HTMLImageElement | null;
    if (!img || img.src.startsWith('data:')) return;
    img.src = this.imagenRespaldo;
  }
}