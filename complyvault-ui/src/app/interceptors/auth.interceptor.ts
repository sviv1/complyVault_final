import { Injectable } from '@angular/core';
import { HttpEvent, HttpHandler, HttpInterceptor, HttpRequest } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable()
export class AuthInterceptor implements HttpInterceptor {
  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    const username = (environment as any).basicAuthUsername as string | undefined;
    const password = (environment as any).basicAuthPassword as string | undefined;

    // Only attach header if credentials are configured and the request targets our API
    const shouldAttach = !!username && !!password && req.url.startsWith(environment.apiUrl);

    if (shouldAttach) {
      const authHeader = 'Basic ' + btoa(`${username}:${password}`);
      const authReq = req.clone({
        setHeaders: {
          Authorization: authHeader
        }
      });
      return next.handle(authReq);
    }

    return next.handle(req);
  }
}
