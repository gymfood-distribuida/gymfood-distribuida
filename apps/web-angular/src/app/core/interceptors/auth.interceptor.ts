import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { environment } from '../../../environments/environment';

function isBackendRequest(url: string): boolean {
  return (
    url.startsWith('/api/') ||
    url.startsWith(environment.apiBaseUrl) ||
    url.startsWith(environment.authApiUrl) ||
    url.startsWith(environment.adminApiUrl) ||
    url.startsWith(environment.notificationApiUrl)
  );
}

function isPublicAuthEndpoint(url: string): boolean {
  return (
    url.includes('/api/auth/login') ||
    url.includes('/api/auth/register') ||
    url.includes('/api/auth/invitations/accept')
  );
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const backendCall = isBackendRequest(req.url);
  const token = auth.getAccessToken();

  const outgoing =
    backendCall && token && !req.headers.has('Authorization')
      ? req.clone({
          setHeaders: {
            Authorization: `Bearer ${token}`
          }
        })
      : req;

  return next(outgoing).pipe(
    catchError((error: unknown) => {
      if (
        backendCall &&
        !isPublicAuthEndpoint(req.url) &&
        error instanceof HttpErrorResponse &&
        error.status === 401
      ) {
        auth.logout(false);
        void router.navigate(['/auth']);
      }
      return throwError(() => error);
    })
  );
};
