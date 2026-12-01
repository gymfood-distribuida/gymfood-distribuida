import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { NotificationRecord } from '../models/gymfood.models';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private http = inject(HttpClient);
  private readonly API_URL = environment.notificationApiUrl;

  getHistory(): Observable<NotificationRecord[]> {
    return this.http.get<NotificationRecord[]>(this.API_URL);
  }

  sendTestWelcome(fullName: string, email: string, role: string): Observable<NotificationRecord> {
    return this.http.post<NotificationRecord>(`${this.API_URL}/welcome`, {
      fullName,
      email,
      role
    });
  }
}