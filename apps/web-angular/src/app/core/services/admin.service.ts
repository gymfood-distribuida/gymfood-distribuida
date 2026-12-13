import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AdminUserSummary,
  CreateInvitationRequest,
  InvitationSummary
} from '../models/gymfood.models';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private http = inject(HttpClient);
  private readonly ADMIN_API = environment.adminApiUrl;

  listInvitations(): Observable<InvitationSummary[]> {
    return this.http.get<InvitationSummary[]>(`${this.ADMIN_API}/invitations`);
  }

  createInvitation(payload: CreateInvitationRequest): Observable<InvitationSummary> {
    return this.http.post<InvitationSummary>(`${this.ADMIN_API}/invitations`, payload);
  }

  revokeInvitation(id: number): Observable<InvitationSummary> {
    return this.http.post<InvitationSummary>(`${this.ADMIN_API}/invitations/${id}/revoke`, {});
  }

  compensateInvitation(id: number): Observable<InvitationSummary> {
    return this.http.post<InvitationSummary>(`${this.ADMIN_API}/invitations/${id}/compensate`, {});
  }

  listUsers(): Observable<AdminUserSummary[]> {
    return this.http.get<AdminUserSummary[]>(`${this.ADMIN_API}/users`);
  }

  deactivateUser(email: string): Observable<AdminUserSummary> {
    return this.http.patch<AdminUserSummary>(
      `${this.ADMIN_API}/users/${encodeURIComponent(email)}/deactivate`,
      {}
    );
  }
}
