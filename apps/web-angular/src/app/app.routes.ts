import { Routes } from '@angular/router';
import { LandingComponent } from './features/landing/landing.component';
import { AuthComponent } from './features/auth/auth.component';
import { StoreComponent } from './features/store/store.component';
import { NotificationsComponent } from './features/notifications/notifications.component';
import { AdminComponent } from './features/admin/admin.component';

export const routes: Routes = [
  { path: '', redirectTo: 'bienvenida', pathMatch: 'full' },
  { path: 'bienvenida', component: LandingComponent },
  { path: 'auth', component: AuthComponent },
  { path: 'tienda', component: StoreComponent },
  { path: 'notificaciones', component: NotificationsComponent },
  { path: 'admin', component: AdminComponent },
  { path: '**', redirectTo: 'bienvenida' }
];