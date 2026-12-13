import { Routes } from '@angular/router';
import { LandingComponent } from './features/landing/landing.component';
import { AuthComponent } from './features/auth/auth.component';
import { CallbackComponent } from './features/auth/callback.component';
import { AcceptInvitationComponent } from './features/auth/accept-invitation.component';
import { StoreComponent } from './features/store/store.component';
import { NotificationsComponent } from './features/notifications/notifications.component';
import { AdminComponent } from './features/admin/admin.component';
import { adminRoleGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'bienvenida', pathMatch: 'full' },
  { path: 'bienvenida', component: LandingComponent },
  { path: 'auth', component: AuthComponent },
  { path: 'callback', component: CallbackComponent },
  { path: 'invitation/accept', component: AcceptInvitationComponent },
  { path: 'tienda', component: StoreComponent },
  { path: 'notificaciones', component: NotificationsComponent },
  { path: 'admin', component: AdminComponent, canActivate: [adminRoleGuard] },
  { path: '**', redirectTo: 'bienvenida' }
];
